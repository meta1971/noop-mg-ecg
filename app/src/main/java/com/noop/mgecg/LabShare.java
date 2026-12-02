package com.noop.mgecg;

// FILE VERSION 0.105.0 (1 Dec 2026): NEW. The door through which the meter-run result of one copy of the app (strap A, B or C) reaches the other copies, for the board
// "Straps A / B / C: gain, corner, ladder" of the Scale lab (LabOneSheet.board). The implementation is LabLink (the private channel of 0.104.0: an explicit broadcast to the other
// copies' LeadLinkReceiver under the signature permission com.noop.mgecg.permission.LEAD_LINK, action com.noop.mgecg.action.LAB_RESULT); LabOneSheet sets it (LabLink.ensure).
// What travels is a LabRecord (113 bytes of checked numbers), not the stored line: received(copy) gives a line rebuilt from those numbers, which LabOne.board(line, uv) turns into text.
// A copy that receives a record does NOT apply anything from it: the board only shows it. NONE (below) is what a tree without LabLink, and the off-phone tests, use.
interface LabShare {
    /** Called on the thread that stored the result (a worker or the UI thread): do not block. */
    void publish(String copy, String line);
    /** The last line received from that copy ("A", "B" or "C"), or null when none. */
    String received(String copy);

    /** Does nothing, has nothing. */
    LabShare NONE = new LabShare() {
        @Override public void publish(String copy, String line) { }
        @Override public String received(String copy) { return null; }
    };

    final class Hub {
        private Hub() { }
        private static volatile LabShare impl = NONE;
        static LabShare get() { return impl; }
        static void set(LabShare s) { impl = s == null ? NONE : s; }
        /** "A", "B" or "C": the copy this build is (CopyB.SFX is "" in copy A). */
        static String me() { return CopyB.SFX.isEmpty() ? "A" : CopyB.SFX; }
    }
}
