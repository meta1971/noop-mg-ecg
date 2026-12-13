package com.noop.mgecg;

import java.util.Locale;
import java.util.TimeZone;

// FILE VERSION 0.108.0 (2 Dec 2026): NEW. The words of the contact-timed lead run (LeadRun.CONTACT_TIMED: a strap stops when it has recorded the run length WITH contact, at the latest at the cap, or after a first
// minute without any contact) and of the automatic Full pulls of a run (LeadPull: "Full pulls: A ✓ C ✓", the one-zip line). Pure Java, no Android classes (tested off the phone). Nothing here is a diagnosis.
// 0.136.0 integration fix M1 (13 Dec): bundleLetters (which copies' pulls go into the one zip: all saved as before, or every pull final with A's and C's saved), leftOutLine, leftOut.
final class LeadCue {
    private LeadCue() { }

    /** "1:12": minutes and seconds, rounded down, never negative. */
    static String mmss(long ms) { long s = Math.max(0L, ms) / 1000L; return String.format(Locale.UK, "%d:%02d", s / 60L, s % 60L); }
    /** The same rounded up (a time still to go: "0:00" only when nothing is left). */
    static String mmssUp(long ms) { long s = (Math.max(0L, ms) + 999L) / 1000L; return String.format(Locale.UK, "%d:%02d", s / 60L, s % 60L); }

    /** "1:12 of contact recorded · 0:48 to go". */
    static String contactLine(long contactMs, long targetMs) { return mmss(contactMs) + " of contact recorded · " + mmssUp(targetMs - contactMs) + " to go"; }

    /** The first line of a contact-timed cue: "L1  ·  strap A records lead I" (the same words as LeadText.cue without its clock). */
    static String head(String run, String letter, String role) {
        if (!LeadText.used(role)) return String.format(Locale.UK, "%s  ·  strap %s is not used in this run", TriGo.base(run), letter);
        return String.format(Locale.UK, "%s  ·  strap %s records %s", TriGo.base(run), letter, LeadText.leadName(role));
    }

    /** The cue of a running contact-timed run, two lines. top = what must be said first (the 10 s check's problem, the lost contact, "no contact yet"; "" = the head line). contactNow = contact this second
     *  (false: the count waits, "(waiting for contact)"). capLeftMs = time to the hard cap: named in its last minute. */
    static String cue(String run, String letter, String role, String top, long contactMs, long targetMs, long capLeftMs, boolean contactNow) {
        String l1 = top == null || top.isEmpty() ? head(run, letter, role) : top;
        String l2 = contactLine(contactMs, targetMs) + (contactNow ? "" : "  (waiting for contact)") + (capLeftMs <= 60000L ? "  ·  stops anyway in " + mmssUp(capLeftMs) : "");
        return l1 + "\n" + l2;
    }

    /** The toast when a contact-timed run stops itself. why = contact_done | cap | no_contact. live = live ECG frames were arriving (no_contact: says which of the two was missing). */
    static String stopText(String why, String letter, String role, long contactMs, long targetMs, int capS, boolean live) {
        if ("contact_done".equals(why)) return "Lead run: " + mmss(contactMs) + " of contact recorded on " + letter + ", stopped.";
        if ("cap".equals(why)) return "Lead run: stopped at the " + mmss(capS * 1000L) + " limit with " + mmss(contactMs) + " of contact on " + letter + " (" + mmss(targetMs) + " wanted).";
        if ("no_contact".equals(why)) return live ? "Lead run: no contact on " + letter + " in the first minute, stopped. Next time: " + LeadText.touchOn(role, letter) + ", then start the run again."
                : "Lead run: no live ECG from strap " + letter + " in the first minute, stopped. Check the strap is connected, then start the run again.";
        return "Lead run stopped.";
    }

    /** The extra part of another strap's line in the home copy: "1:12 of 2:00 contact". */
    static String peerContact(int contactS, int targetS) { return mmss(contactS * 1000L) + " of " + mmss(targetS * 1000L) + " contact"; }

    /** The top line of the copy that watches a contact-timed run (the coordinator): "L2 running: B and C record until each has 2:00 of contact  ·  4:00 at most, 2:41 left  (tap: result now)". */
    static String watchHead(String run, String letters, int targetS, long capLeftMs) {
        return TriGo.base(run) + " running: " + TriGo.names(letters) + (letters != null && letters.length() == 1 ? " records until it has " : " record until each has ") + mmss(targetS * 1000L) + " of contact  ·  "
                + (capLeftMs > 0L ? "at most " + mmssUp(capLeftMs) + " more" : "stopped, waiting for the packets") + "  (tap: result now)";
    }
    /** The top line of the home copy that stopped first and waits for the others: "A stopped with 2:00 of contact  ·  waiting for C  (tap: result now)". */
    static String waitHead(String self, long ownContactMs, String waiting) {
        return self + " stopped with " + mmss(ownContactMs) + " of contact  ·  waiting for " + TriGo.names(waiting) + "  (tap: result now)";
    }

    /** The run sheet's sentence about the run's length and its pulls. */
    static String sheetLine(boolean contactTimed, boolean autoPull, int stopS, int capS) {
        String len = contactTimed ? " Each strap stops when it has " + TriGo.lenText(stopS) + " with contact (" + TriGo.lenText(capS) + " at most; no contact in the first minute: it stops)." : "";
        return len + (autoPull ? " Afterwards each copy makes its own Full pull and this copy puts them into one zip." : " Afterwards: Full pull in each copy that was used.");
    }

    // ------------------------------------------------------------------ the automatic Full pulls (LeadPull)
    static final int WAIT = 0, OK = 1, FAILED = 2;
    /** "Full pulls: A ✓ C …" (✓ saved, ✗ failed, … not yet); one strap: "Full pull: A ✓". states[i] belongs to letters.charAt(i). */
    static String pullsLine(String letters, int[] states) {
        if (letters == null || letters.isEmpty()) return "";
        StringBuilder sb = new StringBuilder(letters.length() == 1 ? "Full pull:" : "Full pulls:");
        for (int i = 0; i < letters.length(); i++) {
            int s = states != null && i < states.length ? states[i] : WAIT;
            sb.append(' ').append(letters.charAt(i)).append(' ').append(s == OK ? "✓" : s == FAILED ? "✗" : "…");
        }
        return sb.toString();
    }
    /** The line under a failed pull: "C: open MG Heart C and tap Send on the reading". */
    static String byHand(String failedLetters) {
        if (failedLetters == null || failedLetters.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < failedLetters.length(); i++) { String l = String.valueOf(failedLetters.charAt(i)); sb.append(sb.length() > 0 ? "; " : "").append(l).append(": open ").append(TriGo.appName(l)).append(" and tap Send on the reading"); }
        return sb.toString();
    }
    /** "One zip for the run: Download/MGpull/MG_run_L1_20261202_2145.zip (3.4 MB)". */
    static String bundleLine(String folder, String name, long bytes) { return "One zip for the run: Download/" + folder + "/" + name + String.format(Locale.UK, " (%.1f MB)", bytes / 1048576.0); }
    /** "MG_run_L1_20261202_2145.zip": the run code and the local time of the shared start. */
    static String bundleName(String run, long atMs, TimeZone tz) {
        java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("yyyyMMdd_HHmm", Locale.UK); f.setTimeZone(tz == null ? TimeZone.getDefault() : tz);
        String r = run == null ? "" : run.replaceAll("[^A-Za-z0-9]", "");
        return "MG_run_" + (r.isEmpty() ? "TRI" : r) + "_" + f.format(new java.util.Date(atMs)) + ".zip";
    }
    /** True for the name of a Full pull zip as ReadingPull writes it ("MG_full_pull_1764712345.zip"): the only names the copies pass to each other and serve. */
    static boolean pullName(String n) { return n != null && n.matches("MG_full_pull_[0-9]{1,12}\\.zip"); }

    // 0.136.0 integration fix M1 (13 Dec, integration run v8): one failed pull no longer loses the run's one zip.
    /** The letters LeadPull's one zip holds, or "" = no zip (yet). Every pull saved, two copies or more: all of them (exactly as before). Every pull final (saved or failed) with A's and C's saved: the saved
     *  ones only (the six limb leads come from A and C; run_bundle.txt names each copy left out, leftOutLine). A pull not in yet, A's or C's failed, or fewer than two saved: "". states[i] belongs to
     *  letters.charAt(i) (WAIT / OK / FAILED; a missing state is WAIT). */
    static String bundleLetters(String letters, int[] states) {
        if (letters == null || letters.isEmpty()) return "";
        StringBuilder ok = new StringBuilder(); boolean allFinal = true;
        for (int i = 0; i < letters.length(); i++) {
            int s = states != null && i < states.length ? states[i] : WAIT;
            if (s == OK) ok.append(letters.charAt(i)); else if (s != FAILED) allFinal = false;
        }
        if (ok.length() == letters.length()) return letters.length() >= 2 ? letters : "";      // every pull saved: as before
        String okL = ok.toString();
        return allFinal && okL.indexOf('A') >= 0 && okL.indexOf('C') >= 0 && okL.length() >= 2 ? okL : "";
    }
    /** run_bundle.txt's line for a copy whose pull is not in the one zip: "B: pull failed, not in this zip". */
    static String leftOutLine(String letter) { return letter + ": pull failed, not in this zip"; }
    /** The letters of all that are not in part, in their order ("ABC", "AC" -> "B"). */
    static String leftOut(String all, String part) {
        StringBuilder sb = new StringBuilder();
        if (all != null) for (int i = 0; i < all.length(); i++) if (part == null || part.indexOf(all.charAt(i)) < 0) sb.append(all.charAt(i));
        return sb.toString();
    }
}
