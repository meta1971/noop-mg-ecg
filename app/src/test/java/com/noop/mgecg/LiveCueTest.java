package com.noop.mgecg;

// FILE VERSION 0.147.0 (19 Dec 2026): (C2) NEW. LiveCue on SYNTHETIC live R16 frames: the lead-on share of the first 5 s / 10 s (2,500 / 5,000 samples) -> 'No contact yet - rest two
//   fingertips on the clasp' / 'This reading will probably fail' (Restart), the prompt gone once contact comes, the 10-s rule still judging the first 10 s, the verdict ending both, the 5 % edges;
//   one() picks one cue in the stated order; the page hooks (source). Synthetic data only.

public final class LiveCueTest {
    private LiveCueTest() {}

    static final String SRC = "app/src/main/java/com/noop/mgecg/";

    /** A live R16 frame (1,584 bytes, type 16 at byte 9) with m samples, the first `on` of them lead-on (tag bit 7), result byte res. */
    static byte[] frame(int m, int on, int res) {
        byte[] f = new byte[1584]; f[0] = (byte) 0xAA; f[8] = 47; f[9] = 16; f[23] = (byte) res; f[32] = (byte) (m & 0xFF); f[33] = (byte) (m >> 8);
        for (int k = 0; k < m; k++) { int raw = (int) (2000 * Math.sin(k / 9.0)); int v = raw & 0x3FFFF; f[34 + 3 * k] = (byte) ((k < on ? 0x80 : 0) | ((v >> 16) & 3)); f[35 + 3 * k] = (byte) (v >> 8); f[36 + 3 * k] = (byte) v; }
        return f;
    }

    public static void main(String[] a) throws Exception {
        T.suite("LiveCueTest");
        c2();
        System.exit(T.done());
    }

    static void c2() throws Exception {
        LiveCue.Contact c = new LiveCue.Contact();
        c.feedFrame(frame(245, 0, 0)); for (int i = 0; i < 4; i++) c.feedFrame(frame(500, 0, 0));
        T.eq("C2: under 5 s of counted samples (2,216: the first frame's 25 forced-on and 241-244 left out): no cue yet", LiveCue.OK, c.state());
        c.feedFrame(frame(500, 0, 0));
        T.eq("C2: first 5 s (2,500 samples) with no lead-on: NO_CONTACT_YET", LiveCue.NO_CONTACT_YET, c.state());
        T.ok("C2: one app-log line when it is decided", String.valueOf(c.takeLog()).startsWith("CONTACT_START first_5s_lead_on=0.000 state=no_contact_yet") && c.takeLog() == null);
        for (int i = 0; i < 5; i++) c.feedFrame(frame(500, 0, 0));
        T.eq("C2: first 10 s with no lead-on: LIKELY_FAIL (Restart)", LiveCue.LIKELY_FAIL, c.state());
        T.ok("C2: its log line names the basis (23 of 25 failed readings)", String.valueOf(c.takeLog()).contains("state=likely_fail (23 of 25 failed readings had no contact in their first 10 s)"));
        c.feedFrame(frame(500, 500, 0));
        T.eq("C2: LIKELY_FAIL stays when contact comes after 10 s", LiveCue.LIKELY_FAIL, c.state());
        c.feedFrame(frame(500, 500, 1));
        T.eq("C2: the strap's verdict ends it", LiveCue.OK, c.state());
        c.reset(); T.eq("C2: reset", LiveCue.OK, c.state());

        LiveCue.Contact g = new LiveCue.Contact();
        g.feedFrame(frame(245, 0, 0)); for (int i = 0; i < 5; i++) g.feedFrame(frame(500, 0, 0));
        T.eq("C2: no contact in 5 s", LiveCue.NO_CONTACT_YET, g.state());
        g.feedFrame(frame(500, 460, 0));
        T.eq("C2: a frame with 92 % lead-on samples: the prompt goes", LiveCue.OK, g.state());
        for (int i = 0; i < 4; i++) g.feedFrame(frame(500, 500, 0));
        T.eq("C2: first 10 s at 46 % lead-on: no 'likely fail'", LiveCue.OK, g.state());

        LiveCue.Contact e1 = new LiveCue.Contact(), e2 = new LiveCue.Contact();
        e1.feedFrame(frame(245, 0, 0)); e1.feedFrame(frame(500, 124, 0)); for (int i = 0; i < 4; i++) e1.feedFrame(frame(500, 0, 0));
        e2.feedFrame(frame(245, 0, 0)); e2.feedFrame(frame(500, 125, 0)); for (int i = 0; i < 4; i++) e2.feedFrame(frame(500, 0, 0));
        T.ok("C2: 5 % edge: 124 of 2,500 lead-on -> cue, 125 -> none", e1.state() == LiveCue.NO_CONTACT_YET && e2.state() == LiveCue.OK);
        LiveCue.Contact f1 = new LiveCue.Contact(); byte[] ff = frame(245, 25, 0); for (int k = 241; k <= 244; k++) ff[34 + 3 * k] |= (byte) 0x80; f1.feedFrame(ff); f1.feedFrame(frame(500, 120, 0)); for (int i = 0; i < 4; i++) f1.feedFrame(frame(500, 0, 0));
        T.ok("C2: the first frame's 25 forced-on samples and samples 241-244 are not counted (120 counted, not 149: under 125 of 2,500 -> cue)", f1.state() == LiveCue.NO_CONTACT_YET);
        LiveCue.Contact e3 = new LiveCue.Contact(), e4 = new LiveCue.Contact();
        e3.feedFrame(frame(245, 0, 0)); e4.feedFrame(frame(245, 0, 0));
        for (int i = 0; i < 10; i++) { e3.feedFrame(frame(500, i == 9 ? 249 : 0, 0)); e4.feedFrame(frame(500, i == 9 ? 250 : 0, 0)); }
        T.ok("C2: 10-s edge: 249 of 5,000 -> likely fail, 250 -> not", e3.state() == LiveCue.LIKELY_FAIL && e4.state() != LiveCue.LIKELY_FAIL);
        LiveCue.Contact v = new LiveCue.Contact(); v.feedFrame(frame(500, 0, 1)); for (int i = 0; i < 12; i++) v.feedFrame(frame(500, 0, 0));
        T.eq("C2: after a verdict nothing more is judged", LiveCue.OK, v.state());
        LiveCue.Contact s = new LiveCue.Contact(); s.feedFrame(frame(0, 0, 0)); s.feedFrame(new byte[10]); s.feedFrame(null);
        T.eq("C2: status-only, short and null frames ignored", LiveCue.OK, s.state());

        // one(): the order
        T.eq("one(): likely fail first, in the coach's no-contact hint", LiveCue.FAIL_TITLE + "|103", t(LiveCue.one(CoachRules.NO_CONTACT, true, 0.4, true, 8.0, LiveCue.LIKELY_FAIL, false)));
        T.ok("one() (audit C2): the contact words never as a third cue: only in place of the no-contact hint", LiveCue.one(CoachRules.MOVING, false, 0.4, false, 8.0, LiveCue.LIKELY_FAIL, false) == null && LiveCue.one(CoachRules.SETTLING, false, Double.NaN, false, Double.NaN, LiveCue.NO_CONTACT_YET, false) == null);
        T.ok("one() (audit F4): the guided phase cue first, with its safety line", t(LiveCue.one(new String[] { "Start now", "Stop if" }, CoachRules.NO_CONTACT, true, 0.4, true, 8.0, LiveCue.LIKELY_FAIL, false)).equals("Start now|104") && LiveCue.one(new String[] { "Start now", "Stop if" }, CoachRules.NOISY, false, 0, false, 0, 0, false)[1].equals("Stop if"));
        T.eq("one(): then no contact yet", LiveCue.NO_CONTACT_TITLE + "|102", t(LiveCue.one(CoachRules.NO_CONTACT, true, 0.4, false, Double.NaN, LiveCue.NO_CONTACT_YET, false)));
        T.eq("one(): the early cue alone keeps its 0.144.0 words and key 100", EcgPage.CUE_TITLE + "|100", t(LiveCue.one(CoachRules.NOISY, true, 0.4, false, Double.NaN, LiveCue.OK, false)));
        T.ok("one(): the early cue never over moving / no contact / resetting (the coach's words win)", LiveCue.one(CoachRules.MOVING, true, 0.4, false, Double.NaN, LiveCue.OK, false) == null
                && LiveCue.one(CoachRules.NO_CONTACT, true, 0.4, false, Double.NaN, LiveCue.OK, false) == null && LiveCue.one(CoachRules.RESETTING, true, 0.4, false, Double.NaN, LiveCue.OK, false) == null);
        T.ok("one(): nothing on -> null", LiveCue.one(CoachRules.GOOD, false, Double.NaN, false, Double.NaN, LiveCue.OK, false) == null);
        T.eq("C2: the words (audit text: the coach's own words, British 'probably')", "No contact yet - rest two fingertips on the clasp / This reading will probably fail", LiveCue.NO_CONTACT_TITLE + " / " + LiveCue.FAIL_TITLE);
        String ep = T.text(SRC + "EcgPage.java"), lv = T.text(SRC + "Live500.java");
        T.ok("C2: Live500 feeds CONTACT every frame (after the early cue) and resets it with the reading", lv.contains("try { CONTACT.feedFrame(f); String c7 = CONTACT.takeLog();") && lv.contains("try { CONTACT.reset(); } catch (Throwable ignored) { }      // 0.147.0 C2"));
        T.ok("C2: EcgPage: one cue on the status line and the card; Restart through the page's own start button with its OWN stop reason (review BUG-3: was the guided-run stop 2)", ep.contains("String[] c7 = cue147(coachKind, resU);") && ep.contains("String[] c7 = cue147(coachKind, UxKit.research(a));")
                && ep.contains("boolean rs = restartShown147(running, guide.active(), LeadRun.active(), Live500.CONTACT.restartState(), coachKind);") && ep.contains("restartAt147 = now; stopReason = STOP_RESTART; start.performClick();")
                && !ep.substring(ep.indexOf("private void restart147() {"), ep.indexOf("private void restart147() {") + 1500).contains("stopReason = 2"));
        T.ok("C2 (review BUG-3): restart147 returns at once inside a guided run or a lead run", ep.contains("if (guide.active() || LeadRun.active()) return;      // review BUG-3"));
        T.eq("C2 (review BUG-3): the stop note and words of a Restart", "restart / by Restart (no contact)", EcgPage.stopNote147(EcgPage.STOP_RESTART) + " / " + EcgPage.stopWords147(EcgPage.STOP_RESTART));
        T.eq("C2 (review BUG-3): the other stop notes unchanged", "hand auto run lift lead", EcgPage.stopNote147(0) + " " + EcgPage.stopNote147(1) + " " + EcgPage.stopNote147(2) + " " + EcgPage.stopNote147(3) + " " + EcgPage.stopNote147(4));
        T.ok("C2 (review BUG-3): Restart shown only while LIKELY_FAIL + the coach's no-contact, never in a guided or lead run, never once contact is back",
                EcgPage.restartShown147(true, false, false, LiveCue.LIKELY_FAIL, CoachRules.NO_CONTACT) && !EcgPage.restartShown147(true, true, false, LiveCue.LIKELY_FAIL, CoachRules.NO_CONTACT)
                && !EcgPage.restartShown147(true, false, true, LiveCue.LIKELY_FAIL, CoachRules.NO_CONTACT) && !EcgPage.restartShown147(true, false, false, LiveCue.LIKELY_FAIL, CoachRules.GOOD)
                && !EcgPage.restartShown147(false, false, false, LiveCue.LIKELY_FAIL, CoachRules.NO_CONTACT) && !EcgPage.restartShown147(true, false, false, LiveCue.OK, CoachRules.NO_CONTACT));
        T.ok("C2 (review BUG-3): the stop note line and the result words use the helpers; a Restart never auto-sends (only stop reason 2 does)", ep.contains("ReadingNotes.put(d, startSec, \"stop\", stopNote147(stopReason));") && ep.contains(".append(stopWords147(stopReason))") && ep.contains("if (stopReason == 2 && !wasStand && !gecgRan147) { try { SendFlow.autoSend("));
        String lc = T.text(SRC + "LiveCue.java").replaceAll("(?m)^\\s*//.*$", "");
        T.ok("C2: LiveCue is pure (no Android, no store, no send)", !lc.contains("android.") && !lc.contains("ReadingNotes") && !lc.contains("SharedPreferences") && !lc.contains("send"));
    }

    static String t(String[] c) { return c == null ? "null" : c[0] + "|" + c[2]; }
}
