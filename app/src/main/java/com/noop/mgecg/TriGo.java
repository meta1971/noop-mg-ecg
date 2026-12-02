package com.noop.mgecg;

import java.util.Locale;
import java.util.TimeZone;

// FILE VERSION 0.104.0 (1 Dec 2026): lead runs have ONE fixed length shared by all copies (extra tri_stop_s, STOP_S = 120 s; the wearing texts say that length, they said 60 s while the 12-lead screen said 3 minutes); run LS (swap test: the placement of L1 with strap B in place of C). 0.98.0 (28 Nov 2026): lead runs L4 (six leads, wrist only), L5 (six leads + closure) and L6 (seven leads: a chest lead at V1 to V6; the run code carries the site, L6V1 .. L6V6) for the 12-lead session (decode log 508). 0.88.0 (24 Nov 2026): lead runs L1 / L2 / L3 ride on TRI-GO (extra tri_run; titles, wearing text and the role of each copy; decode log 436). 0.78.0 (21 Nov 2026): TRI-GO. One tap (ECG tab > Lab > T) in any of the three copies of the app (A com.noop.mgecg, B .b, C .c) starts the ECG reading in all installed copies at ONE shared phone-clock time.
// The tapped copy fixes the start time (tap + LEAD_MS), arms itself and launches the other installed copies in turn (explicit intent, extras tri_at / tri_chain / tri_home, same flags as the widget's start); each copy arms the same start time
// and launches the next one; the last one brings the tapped copy back to the front. Every copy presses its own START at the start time (late, at once, if its strap was still connecting). Pure helpers, no Android classes (tested off the phone, XQ78).
final class TriGo {
    static final String[] PKGS = { "com.noop.mgecg", "com.noop.mgecg.b", "com.noop.mgecg.c" };      // copy A, B, C (the applicationIds of build.gradle)
    static final String ACTIVITY = "com.noop.mgecg.MainActivity";                                  // the namespace is the same in all three copies
    static final String X_AT = "tri_at", X_CHAIN = "tri_chain", X_HOME = "tri_home";
    static final String X_RUN = "tri_run";     // 0.88.0: the lead run this shared start belongs to ("" = a plain TRI-GO)
    /** 0.88.0 lead runs (decode log 436). Codes, titles, how to wear and touch, and what each copy records. Lead signs follow 400 / 420: a strap reads (skin under the strap) minus (what touches the clasp). */
    static final String[] RUNS = { "L1", "L2", "L3", "L4", "L5", "L6", "LS" };
    /** 0.104.0: the length of a lead run in seconds, the same in every copy (extra X_STOP along the TRI-GO chain; a copy stops this long after its own fire time). */
    static final String X_STOP = "tri_stop_s";
    static final int STOP_S = 120;
    static int stopS(int s) { return s < 30 || s > 600 ? STOP_S : s; }
    /** "2 minutes", "90 s": the run length as the wearing texts say it. */
    static String lenText(int s) { return s % 60 == 0 ? (s / 60 == 1 ? "1 minute" : (s / 60) + " minutes") : s + " s"; }
    static final String STILL = "Keep still for " + lenText(STOP_S) + "; the run stops by itself.";
    /** The chest site of a run code "L6V1" .. "L6V6" as "V1" .. "V6"; "" for any other code. */
    static String site(String r) { return r != null && r.length() == 4 && r.startsWith("L6V") && r.charAt(3) >= '1' && r.charAt(3) <= '6' ? "V" + r.charAt(3) : ""; }
    /** The run without its site: "L6V3" -> "L6". */
    static String base(String r) { return site(r).isEmpty() ? r : "L6"; }
    /** Where the pod goes for a chest site (standard 12-lead landmarks; the gap between two ribs is a "space"). */
    static String siteWhere(String v) {
        if ("V1".equals(v)) return "V1: fourth space, right edge of the breastbone";
        if ("V2".equals(v)) return "V2: fourth space, left edge of the breastbone";
        if ("V3".equals(v)) return "V3: halfway between V2 and V4";
        if ("V4".equals(v)) return "V4: fifth space, in line with the middle of the collarbone";
        if ("V5".equals(v)) return "V5: level with V4, in line with the front of the armpit";
        if ("V6".equals(v)) return "V6: level with V4, in line with the middle of the armpit";
        return "";
    }
    static String runTitle(String r) {
        if (!site(r).isEmpty()) return "L6   Seven leads, chest at " + site(r);
        if ("L4".equals(r)) return "L4   Six leads, wrist only";
        if ("L5".equals(r)) return "L5   Six leads + closure";
        if ("L6".equals(r)) return "L6   Seven leads: add a chest lead";
        if ("L1".equals(r)) return "L1   Six leads: wrist + ankle";
        if ("L2".equals(r)) return "L2   Closure: two straps on the ankle";
        if ("L3".equals(r)) return "L3   Twin: both wrists";
        if ("LS".equals(r)) return "LS   Swap test: strap B in place of C";
        return "";
    }
    static final String L4_HOW = "Strap A on the left wrist, its wire (T clip on the clasp) to a foil on the left big toe, as in the 22 Nov toe reading, no tone playing. Strap C on the same wrist beside A, RIGHT fingertip on C's clasp. Sit. " + STILL + " A records minus lead III, C lead I; II, aVR, aVL and aVF follow from the two.";
    static String runHow(String r) {
        if (!site(r).isEmpty()) return L4_HOW + " Strap B with its pod on the chest at " + siteWhere(site(r)) + ", LEFT fingertip on B's clasp. Keep the left wrist and the foil off bare chest skin (cloth between). B records the chest against the left arm; the chest lead V follows from all three.";
        if ("L4".equals(r)) return L4_HOW + " Strap B is not used.";
        if ("L5".equals(r)) return L4_HOW + " Strap B on the left ankle, ankle resting on the right knee, cloth between wrist and ankle, RIGHT fingertip on B's clasp: lead II, so I + III can be set against II (closure). B's finger contact has failed before.";
        if ("L6".equals(r)) return L4_HOW + " Strap B with its pod on the chest at the site you choose (V1 to V6), LEFT fingertip on B's clasp. Cloth between the left wrist and bare chest skin.";
        if ("L1".equals(r)) return "Strap A on the left wrist, strap C on the left ankle. Sit, left ankle resting on the right knee. RIGHT fingertip on A's clasp, LEFT fingertip on C's clasp. " + STILL + " A records lead I, C lead III; II, aVR, aVL and aVF follow from the two. Strap B is not used.";
        if ("L2".equals(r)) return "Straps B and C side by side on the left ankle, ankle resting on the right knee. RIGHT fingertip on B's clasp, LEFT fingertip on C's clasp. " + STILL + " B records lead II, C lead III; lead I = II minus III, to set against run L1. Strap A is not used.";
        if ("LS".equals(r)) return "As run L1, with strap B where C was: strap A on the left wrist, strap B on the left ankle. Sit, left ankle resting on the right knee. RIGHT fingertip on A's clasp, LEFT fingertip on B's clasp. " + STILL + " A records lead I, B lead III: set against run L1 it shows what belongs to the strap and what to the place. Strap C is not used.";
        if ("L3".equals(r)) return "Strap A on the left wrist, strap B on the right wrist, forearms crossed on the table. RIGHT fingertip on A's clasp, LEFT fingertip on B's clasp. " + STILL + " A records lead I, B the same lead upside down: the two straps should agree. Strap C is not used.";
        return "";
    }
    /** What the copy with this letter records in a run; "" for an unknown run. */
    static String role(String r, String letter) {
        if ("L4".equals(r) || "L5".equals(r) || "L6".equals(base(r))) {
            if ("A".equals(letter)) return "minus III: left wrist, wire to the left big toe";
            if ("C".equals(letter)) return "I: left wrist beside A, right fingertip on the clasp";
            if ("B".equals(letter)) {
                if ("L5".equals(r)) return "II: left ankle, right fingertip on the clasp";
                if (!site(r).isEmpty()) return "V minus LA at " + site(r) + ": pod on the chest, left fingertip on the clasp";
                if ("L6".equals(r)) return "V minus LA at a chest site: pod on the chest, left fingertip on the clasp";
            }
            return "not used";
        }
        if ("L1".equals(r)) return "A".equals(letter) ? "I: left wrist, right fingertip on the clasp" : "C".equals(letter) ? "III: left ankle, left fingertip on the clasp" : "not used";
        if ("L2".equals(r)) return "B".equals(letter) ? "II: left ankle, right fingertip on the clasp" : "C".equals(letter) ? "III: left ankle, left fingertip on the clasp" : "not used";
        if ("LS".equals(r)) return "A".equals(letter) ? "I: left wrist, right fingertip on the clasp" : "B".equals(letter) ? "III: left ankle, left fingertip on the clasp" : "not used";
        if ("L3".equals(r)) return "A".equals(letter) ? "I: left wrist, right fingertip on the clasp" : "B".equals(letter) ? "minus I: right wrist, left fingertip on the clasp" : "not used";
        return "";
    }
    static boolean isRun(String r) { if (r == null) return false; for (String k : RUNS) if (k.equals(r)) return true; return !site(r).isEmpty(); }
    static final long LEAD_MS = 30000L;        // from the tap to the shared start: time to put both hands on the clasps
    static final long PAST_MS = 5000L;         // an arriving start time may be this far in the past ...
    static final long AHEAD_MS = 120000L;      // ... and this far ahead (anything else is refused)
    static final long GIVE_UP_MS = 150000L;    // a copy that has not reached the reading page this long after the start time drops it
    static final long FORWARD_MS = 1200L;      // a launched copy waits this long (its page is up) before it launches the next one

    private TriGo() { }

    static boolean isCopy(String p) {
        if (p == null) return false;
        for (String k : PKGS) if (k.equals(p)) return true;
        return false;
    }

    /** Letter of a copy: A, B, C, or ? */
    static String suffix(String pkg) {
        if (pkg == null) return "?";
        if (pkg.equals(PKGS[0])) return "A";
        if (pkg.equals(PKGS[1])) return "B";
        if (pkg.equals(PKGS[2])) return "C";
        return "?";
    }

    /** The other installed copies, in the order A, B, C, comma separated; installed[i] says whether PKGS[i] is installed. */
    static String chain(String self, boolean[] installed) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < PKGS.length; i++) {
            if (PKGS[i].equals(self)) continue;
            if (installed == null || i >= installed.length || !installed[i]) continue;
            if (sb.length() > 0) sb.append(',');
            sb.append(PKGS[i]);
        }
        return sb.toString();
    }

    /** The first package of a chain, or "" (also "" when it is not one of our three, so an intent cannot make the app launch anything else). */
    static String first(String chain) {
        if (chain == null || chain.isEmpty()) return "";
        int k = chain.indexOf(',');
        String f = k < 0 ? chain : chain.substring(0, k);
        return isCopy(f) ? f : "";
    }

    static String rest(String chain) {
        if (chain == null) return "";
        int k = chain.indexOf(',');
        return k < 0 ? "" : chain.substring(k + 1);
    }

    static boolean acceptable(long at, long now) { return at >= now - PAST_MS && at <= now + AHEAD_MS; }

    static boolean expired(long at, long now) { return now > at + GIVE_UP_MS; }

    /** Next check: every 250 ms, and exactly at the start time for the last one. */
    static long tickDelay(long left) { return left <= 0L ? 1L : Math.min(250L, left); }

    static String clock(long at, TimeZone tz) {
        java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("HH:mm:ss", Locale.UK);
        f.setTimeZone(tz);
        return f.format(new java.util.Date(at));
    }

    static String pill(long at, long now, TimeZone tz) {
        long s = (at - now + 999L) / 1000L;
        if (s < 0L) s = 0L;
        return "TRI-GO: all three straps start together at " + clock(at, tz) + "\nin " + s + " s    (tap to cancel)";
    }
}
