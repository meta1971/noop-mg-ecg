package com.noop.mgecg;

// FILE VERSION 0.154.0 (24 Dec 2026): (PADS) the gel-pad runs (LeadPads) are runs: title, words, roles; the lying ones use the chest result card. Older runs unchanged.
// FILE VERSION 0.145.0 (17 Dec 2026): (COPYH) copy H (MG Heart H10) is never part of a TRI-GO: chain() gives no other copy in copy H, so it never makes another installed copy read its strap (copyhaudit fix). A no-op in A, B and C.
// FILE VERSION 0.136.0 (12 Dec 2026, part L): run family LB, "Bridge, lying down" (leadmatrix/recommendation.md; the 4-device evening): codes LBV1 .. LBV6 (lbSite(), LB_RUNS; base() "LB"; isRun; isBridgeRun),
//   PLACEMENT OF 13 DEC (decided; clasp on the pod, the wire-free "drawn-in bridge", ergo2/solution.md section 3): A = lead I from the left upper arm (band level with the nipple, pod turned toward the
//   breastbone; right INDEX on the clasp; at V2 the band slides up to just below the armpit fold and the right MIDDLE finger takes it), B = V<k> minus RA (pod taped at V<k>, clasp up through a towel with a
//   hole; right THUMB), C = lead III (band closed, pod skin side DOWN, taped on the bare front of the left thigh where the left fingertips land, clasp up; LEFT INDEX + MIDDLE); the Polar H10 module turned to
//   the back (or off) for these runs. V3 is the wire-free site, V2 a stretch; V1 and V4 to V6 wait for the wired layout. runTitle / runHow / role for them; "LB" alone is a menu code only (generic texts,
//   never a run: isRun("LB") is false). positionFor: "left upper arm" -> "Bicep L" (EcgPage.POSITION), "pod taped at V<k>" (or the 12 Dec "pod taped on the chest at V<k>") -> "Chest V<k>", "left thigh" ->
//   "Thigh L" (new values of the existing pos note; no new column). Every older code, text, role and position is unchanged.
// FILE VERSION 0.123.0 (REV123 review, 8 Dec 2026): wearing texts only (runHow, what the Lead runs page, the Lab sheet and the old sheet show; never recorded or sent): POSTURE's
//   protocol (7 Dec, items 3-5) names a dry cloth where bare skin of two limbs would touch. L1 and LS now say 'a dry cloth between the left wrist and the ankle' as L7 and L9 do
//   (so the page draws it and its checklist asks for it); L3 and L8 say 'a folded dry cloth between the forearms where they cross'. Roles, leads, timing and commands unchanged.
// FILE VERSION 0.119.0 (6 Dec 2026): hands-only runs L9 to L12 (no wire): L9 Goldberger aVF (C's clasp under a RIGHT and a LEFT fingertip at once sits between the arms: C = III + w I), L10 floor (B and C read leg against leg,
// their clasps resting on the other leg's bare skin, A gives the beat times), L11 hands-free lead I (arms folded on the table, the clasps resting on the other forearm; gains as L8), L12 chest leads with no wire (two
// chest pods held by a fingertip each, A on lead I; codes L12a / L12b / L12c = chest pairs V1 + V4, V2 + V5, V3 + V6, pair(), pairText(); C, held by the LEFT index, takes the medial site, B, held by the RIGHT index,
// the lateral one, so the right thumb or middle finger also reaches A's clasp on the left wrist lying beside it). RUNS, runTitle, runHow, role for them; sameLead also for L11; base() of a pair code is "L12".
// L1 to L8, L6V1 .. L6V6 and LS are unchanged.
// FILE VERSION 0.114.0 (5 Dec 2026): runs L7 (closure, no wires) and L8 (gain match, three straps on lead I). RUNS gets L7 and L8 after L5; runTitle, runHow and role for them (no wire, no toe foil, no chest pod:
// fingertips on the clasps only); sameLead(run) (true for L8: every strap records the same lead, the home copy shows the gain match card instead of six leads). L1 to L6 and LS are unchanged.
// FILE VERSION 0.108.0 (2 Dec 2026): the wearing texts say the run stops after 2 minutes WITH contact (LeadRun.CONTACT_TIMED).

import java.util.Locale;
import java.util.TimeZone;

// FILE VERSION 0.107.0 (2 Dec 2026): a lead run uses only its own straps (straps(): L1 AC, L2 BC, L3 AB, L4 AC, L5 / L6 / L6V1..V6 ABC, LS AB; "" = a plain TRI-GO, every installed copy): chain(self, installed, run) launches only those;
// uses() / names() / pkgOf() / appName(); positionFor(role) (the strap position a run sets); sendTo() (packet targets: the run's straps and the home copy); answerDeadline() (the home copy gives up on a launched copy 8 s after
// its launch); pill() names the straps that start and carries the fingertip line and one status line per other copy. runHow() no longer ends with "Strap X is not used". Pure helpers, no Android classes.
// FILE VERSION 0.104.0 (1 Dec 2026): lead runs have ONE fixed length shared by all copies (extra tri_stop_s, STOP_S = 120 s; the wearing texts say that length, they said 60 s while the 12-lead screen said 3 minutes); run LS (swap test: the placement of L1 with strap B in place of C). 0.98.0 (28 Nov 2026): lead runs L4 (six leads, wrist only), L5 (six leads + closure) and L6 (seven leads: a chest lead at V1 to V6; the run code carries the site, L6V1 .. L6V6) for the 12-lead session (decode log 508). 0.88.0 (24 Nov 2026): lead runs L1 / L2 / L3 ride on TRI-GO (extra tri_run; titles, wearing text and the role of each copy; decode log 436). 0.78.0 (21 Nov 2026): TRI-GO. One tap (ECG tab > Lab > T) in any of the three copies of the app (A com.noop.mgecg, B .b, C .c) starts the ECG reading in all installed copies at ONE shared phone-clock time.
// The tapped copy fixes the start time (tap + LEAD_MS), arms itself and launches the other installed copies in turn (explicit intent, extras tri_at / tri_chain / tri_home, same flags as the widget's start); each copy arms the same start time
// and launches the next one; the last one brings the tapped copy back to the front. Every copy presses its own START at the start time (late, at once, if its strap was still connecting). Pure helpers, no Android classes (tested off the phone, XQ78).
final class TriGo {
    static final String[] PKGS = { "com.noop.mgecg", "com.noop.mgecg.b", "com.noop.mgecg.c" };      // copy A, B, C (the applicationIds of build.gradle)
    static final String ACTIVITY = "com.noop.mgecg.MainActivity";                                  // the namespace is the same in all three copies
    static final String X_AT = "tri_at", X_CHAIN = "tri_chain", X_HOME = "tri_home";
    static final String X_RUN = "tri_run";     // 0.88.0: the lead run this shared start belongs to ("" = a plain TRI-GO)
    /** 0.88.0 lead runs (decode log 436). Codes, titles, how to wear and touch, and what each copy records. Lead signs follow 400 / 420: a strap reads (skin under the strap) minus (what touches the clasp). */
    static final String[] RUNS = { "L1", "L2", "L3", "L4", "L5", "L7", "L8", "L6", "LS", "L9", "L10", "L11", "L12" };      // 0.114.0: L7, L8 after L5; 0.119.0: L9 to L12 (L12 = the chest pairs L12a .. L12c)
    /** 0.104.0: the length of a lead run in seconds, the same in every copy (extra X_STOP along the TRI-GO chain; a copy stops this long after its own fire time). */
    static final String X_STOP = "tri_stop_s";
    static final int STOP_S = 120;
    static int stopS(int s) { return s < 30 || s > 600 ? STOP_S : s; }
    /** "2 minutes", "90 s": the run length as the wearing texts say it. */
    static String lenText(int s) { return s % 60 == 0 ? (s / 60 == 1 ? "1 minute" : (s / 60) + " minutes") : s + " s"; }
    static final String STILL = "Keep still until " + lenText(STOP_S) + " of contact are recorded; the run stops by itself.";      // 0.108.0 merge: contact-timed runs
    /** The chest site of a run code "L6V1" .. "L6V6" as "V1" .. "V6"; "" for any other code. */
    static String site(String r) { return r != null && r.length() == 4 && r.startsWith("L6V") && r.charAt(3) >= '1' && r.charAt(3) <= '6' ? "V" + r.charAt(3) : ""; }
    /** The run without its site: "L6V3" -> "L6"; 0.119.0: "L12b" -> "L12"; 0.136.0: "LBV2" -> "LB". */
    static String base(String r) { return !site(r).isEmpty() ? "L6" : !pair(r).isEmpty() ? "L12" : !lbSite(r).isEmpty() ? "LB" : r; }
    /** 0.136.0: the chest site of a Bridge run "LBV1" .. "LBV6" as "V1" .. "V6"; "" for any other code (also for "LB" alone). */
    static String lbSite(String r) { return r != null && r.length() == 4 && r.startsWith("LBV") && r.charAt(3) >= '1' && r.charAt(3) <= '6' ? "V" + r.charAt(3) : ""; }
    /** 0.136.0: the Bridge runs in site order. */
    static final String[] LB_RUNS = { "LBV1", "LBV2", "LBV3", "LBV4", "LBV5", "LBV6" };
    /** 0.136.0: true for the Bridge runs LBV1 .. LBV6 (their own result card, LeadBridge). */
    // was: static boolean isBridgeRun(String r) { return !lbSite(r).isEmpty(); }      // 0.154.0 PADS (was)
    static boolean isBridgeRun(String r) { return !lbSite(r).isEmpty() || LeadPads.chest(r); }      // 0.154.0 PADS
    /** 0.136.0: where B's pod goes for a Bridge run (the decided landmarks of 13 Dec; at V5 and V6 the H10 belt is in the way: B goes just above it). */
    static final String LB_COUNT = "the gap just below the 2nd rib (the bump at the top of the breastbone) is the 2nd space; count two more gaps";
    static String lbWhere(String v) {
        if ("V1".equals(v)) return "V1: the 4th intercostal space (the gap below the 4th rib) at the RIGHT edge of the breastbone; " + LB_COUNT;
        if ("V2".equals(v)) return "V2: the 4th intercostal space (the gap below the 4th rib) at the LEFT edge of the breastbone; " + LB_COUNT;
        if ("V3".equals(v)) return "V3: halfway between V2 (the 4th intercostal space = the gap below the 4th rib, at the left edge of the breastbone) and V4 (the 5th space, in line with the middle of the collarbone); " + LB_COUNT;
        if ("V4".equals(v)) return "V4: the 5th intercostal space (the gap below the 5th rib), in line with the middle of the collarbone";
        if ("V5".equals(v)) return "V5: the same horizontal level as V4, in line with the front of the armpit; the H10 belt is in the way here, so B goes just above the belt";
        if ("V6".equals(v)) return "V6: the same horizontal level as V4, in line with the middle of the armpit; the H10 belt is in the way here, so B goes just above the belt";
        return "";
    }
    /** 13 Dec: V3 and V2 are reached without a wire; the other sites wait for the wired layout. */
    static boolean lbWireFree(String v) { return "V3".equals(v) || "V2".equals(v); }
    static final String LB_WIRED = "V1, V4-V6: wired layout, when the croc leads and gel tabs arrive";
    /** 13 Dec: the posture of every Bridge run (the decided words). */
    static final String LB_POSTURE = "On your back, one pillow. Left upper arm drawn in on a cloth, elbow on your lower ribs; left index + middle on C's clasp. Right elbow on a towel; right thumb on B's clasp, right index on A's clasp (slide A's band until its clasp is under your index). No other skin on any clasp or pod.";
    /** 13 Dec: what changes at V2 (R3; the decided words). */
    static final String LB_V2 = "Move only B to V2; slide A's band up to just below the armpit fold; right MIDDLE finger on A; skip if it strains.";
    /** 0.119.0: the chest pair of a no-wire chest run "L12a" .. "L12c" as "V1+V4" (C's medial site + B's lateral site); "" for any other code. */
    static String pair(String r) { int i = pairIndex(r); return i < 0 ? "" : "V" + (i + 1) + "+V" + (i + 4); }
    private static int pairIndex(String r) { return r != null && r.length() == 4 && r.startsWith("L12") && r.charAt(3) >= 'a' && r.charAt(3) <= 'c' ? r.charAt(3) - 'a' : -1; }
    /** "V1 + V4". */
    static String pairText(String r) { String p = pair(r); return p.isEmpty() ? "" : p.replace("+", " + "); }
    /** The chest site of strap C (held by the LEFT index fingertip: the medial site V1 .. V3) in a pair run; "" otherwise. */
    static String pairC(String r) { int i = pairIndex(r); return i < 0 ? "" : "V" + (i + 1); }
    /** The chest site of strap B (held by the RIGHT index fingertip: the lateral site V4 .. V6) in a pair run; "" otherwise. */
    static String pairB(String r) { int i = pairIndex(r); return i < 0 ? "" : "V" + (i + 4); }
    /** The pair codes in their order. */
    static final String[] PAIRS = { "L12a", "L12b", "L12c" };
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
        if (LeadPads.is(r)) return r + "   " + LeadPads.title(r);      // 0.154.0 PADS
        if (!lbSite(r).isEmpty()) return "LB   Bridge lying down, chest " + lbSite(r) + " (3 straps + H10)";      // 0.136.0
        if ("LB".equals(r)) return "LB   Bridge lying down, chest V1 to V6 (3 straps + H10)";
        if (!site(r).isEmpty()) return "L6   Seven leads, chest at " + site(r);
        if ("L4".equals(r)) return "L4   Six leads, wrist only";
        if ("L5".equals(r)) return "L5   Six leads + closure";
        if ("L6".equals(r)) return "L6   Seven leads: add a chest lead";
        if ("L1".equals(r)) return "L1   Six leads: wrist + ankle";
        if ("L2".equals(r)) return "L2   Closure: two straps on the ankle";
        if ("L3".equals(r)) return "L3   Twin: both wrists";
        if ("LS".equals(r)) return "LS   Swap test: strap B in place of C";
        if ("L7".equals(r)) return "L7   Closure, no wires: three straps";      // 0.114.0
        if ("L8".equals(r)) return "L8   Gain match: three straps on one lead";
        if (!pair(r).isEmpty()) return "L12   Chest " + pairText(r) + ", no wire";      // 0.119.0
        if ("L9".equals(r)) return "L9   Goldberger aVF: both hands on C, no wires";
        if ("L10".equals(r)) return "L10   Floor: leg to leg, no fingers";
        if ("L11".equals(r)) return "L11   Hands-free lead I: forearms, no fingertips";
        if ("L12".equals(r)) return "L12   Chest leads, no wire: two sites a run";
        return "";
    }
    static final String L4_HOW = "Strap A on the left wrist, its wire (T clip on the clasp) to a foil on the left big toe, as in the 22 Nov toe reading, no tone playing. Strap C on the same wrist beside A, RIGHT fingertip on C's clasp. Sit. " + STILL + " A records minus lead III, C lead I; II, aVR, aVL and aVF follow from the two.";
    static String runHow(String r) {
        if (LeadPads.is(r)) return LeadPads.how(r);      // 0.154.0 PADS
        if (!lbSite(r).isEmpty()) return lbHow(lbSite(r));      // 0.136.0
        if ("LB".equals(r)) return lbHow("");
        if (!site(r).isEmpty()) return L4_HOW + " Strap B with its pod on the chest at " + siteWhere(site(r)) + ", LEFT fingertip on B's clasp. Keep the left wrist and the foil off bare chest skin (cloth between). B records the chest against the left arm; the chest lead V follows from all three.";
        if ("L4".equals(r)) return L4_HOW;
        if ("L5".equals(r)) return L4_HOW + " Strap B on the left ankle, ankle resting on the right knee, cloth between wrist and ankle, RIGHT fingertip on B's clasp: lead II, so I + III can be set against II (closure). B's finger contact has failed before.";
        if ("L6".equals(r)) return L4_HOW + " Strap B with its pod on the chest at the site you choose (V1 to V6), LEFT fingertip on B's clasp. Cloth between the left wrist and bare chest skin.";
        if ("L1".equals(r)) return "Strap A on the left wrist, strap C on the left ankle. Sit, left ankle resting on the right knee, a dry cloth between the left wrist and the ankle (the wrist's bare skin must not touch the leg). RIGHT fingertip on A's clasp, LEFT fingertip on C's clasp. " + STILL + " A records lead I, C lead III; II, aVR, aVL and aVF follow from the two.";
        if ("L2".equals(r)) return "Straps B and C side by side on the left ankle, ankle resting on the right knee. RIGHT fingertip on B's clasp, LEFT fingertip on C's clasp. " + STILL + " B records lead II, C lead III; lead I = II minus III, to set against run L1.";
        if ("LS".equals(r)) return "As run L1, with strap B where C was: strap A on the left wrist, strap B on the left ankle. Sit, left ankle resting on the right knee, a dry cloth between the left wrist and the ankle (the wrist's bare skin must not touch the leg). RIGHT fingertip on A's clasp, LEFT fingertip on B's clasp. " + STILL + " A records lead I, B lead III: set against run L1 it shows what belongs to the strap and what to the place.";
        if ("L3".equals(r)) return "Strap A on the left wrist, strap B on the right wrist, forearms crossed on the table, a folded dry cloth between the forearms where they cross (no bare skin of one arm on the other). RIGHT fingertip on A's clasp, LEFT fingertip on B's clasp. " + STILL + " A records lead I, B the same lead upside down: the two straps should agree.";
        if ("L7".equals(r)) return "Strap A on the left wrist; straps B and C side by side on the left ankle, ankle resting on the right knee, cloth between the wrist and the ankle. RIGHT fingertips on A's and B's clasps (two fingers), LEFT fingertip on C's clasp. " + STILL + " A records lead I, B lead II, C lead III: I + III is set against II (closure) and the three straps' gains against each other, with no wires.";      // 0.114.0
        if ("L8".equals(r)) return "Straps A and C side by side on the left wrist, strap B on the right wrist, forearms crossed on the table, a folded dry cloth between the forearms where they cross (no bare skin of one arm on the other). RIGHT fingertips on A's and C's clasps, LEFT fingertip on B's clasp. " + STILL + " All three record lead I (B upside down): the straps' gains are set against each other on the same heartbeat.";
        if ("L9".equals(r)) return L9_HOW;      // 0.119.0
        if ("L10".equals(r)) return L10_HOW;
        if ("L11".equals(r)) return L11_HOW;
        if (!pair(r).isEmpty()) return l12How(pairC(r), pairB(r));
        if ("L12".equals(r)) return l12How("V1, V2 or V3", "V4, V5 or V6 (the pair you pick: V1 + V4, V2 + V5, V3 + V6)");
        return "";
    }
    /** 0.136.0: the wearing text of a Bridge run at chest site v ("V1" .. "V6"; "" = the site you pick, the menu's generic text). 13 Dec: the decided drawn-in bridge (clasp on the pod). */
    static String lbHow(String v) {
        String at = v.isEmpty() ? "the site you pick (V3, or V2 as a stretch; " + LB_WIRED + ")" : lbWhere(v), k = v.isEmpty() ? "Vk" : v;
        return "Lie on your back on a bed, one pillow, legs straight, shorts on. The Polar H10 keeps recording from copy A: for these runs its belt is turned so the module sits at the BACK just left of the spine (or it is off). "
                + (v.isEmpty() || lbWireFree(v) ? "" : LB_WIRED + "; tonight's drawn-in bridge is set up for V3 and V2. ")
                + ("V2".equals(v) ? "Strap A on the left upper arm, band slid up to just below the armpit fold, pod turned toward your breastbone. " : "Strap A on the left upper arm, band level with your nipple, pod turned toward your breastbone. ") + "Strap C off the ankle, band closed: its pod skin side DOWN, taped on the bare front of the left thigh where your left fingertips land, clasp up. "
                + "Strap B taped at " + at + ": skin wet, hair clipped, plaster or micropore over the pod, clasp up through a dry towel with a hole for the clasp; before the first LB run wait 4 minutes after taping. "
                + LB_POSTURE + " " + ("V2".equals(v) ? LB_V2 + " " : "") + "In the first 10 s press all fingertips firmly for 2 s (the clock marker), then relax. "
                + STILL + " A records lead I, C lead III, B the chest at " + k + " against the right arm (not Wilson): the phone shows I, II, III, aVR, aVL and aVF from A and C; lbscore.py makes the Wilson lead " + k + " = B - (2 A + C) / 3.";
    }
    // 0.119.0: the hands-only runs. No wire, no foil: a clasp reads whatever skin touches it (a fingertip, or any bare skin of a limb: a limb carries the potential of its shoulder or hip). Bare skin of two limbs must
    // touch only where a run says (a clasp touched by both hands sits between them on purpose, L9); everywhere else a dry cloth or a sleeve keeps limbs apart.
    static final String L9_HOW = "Strap A on the left wrist; straps B and C side by side on the left ankle. Sit, left ankle resting on the right knee, a dry cloth between the left wrist and the ankle (the wrist's bare skin must not touch the leg). RIGHT hand: one fingertip on A's clasp, the next fingertip on C's clasp. LEFT hand: one fingertip on B's clasp, the next fingertip on C's clasp, so C's clasp carries a RIGHT and a LEFT fingertip at once (one on each half of the clasp). Fingertips on the clasps only, never on the ankle skin. " + STILL + " A records lead I, B lead III, C aVF: its clasp sits between the two arms, so C = III + w x I with w the right hand's share of the clasp (0.5 = Goldberger's aVF); the card sets C against I / 2 + III.";
    static final String L10_HOW = "Strap A on the left wrist, RIGHT fingertip on A's clasp (A gives the beat times). Strap B on the right ankle, strap C on the left ankle, lower legs bare (shorts, or trousers and socks pushed up). Sit with the legs stretched out and crossed at the ankles, the right leg over the left, and turn each ankle strap until its clasp presses on bare skin of the OTHER leg: B's clasp on the left shin, C's clasp on the right calf. No finger on B or C. The legs may touch each other in this run; keep the left wrist off bare leg skin (hands in the lap on cloth). " + STILL + " B and C read leg against leg, where almost no ECG is left: their noise is the floor of a strap with skin on both contacts, and set against A it shows how much of a reading's noise comes from the hand and fingertip.";
    static final String L11_HOW = "Straps A and C side by side on the left wrist, strap B on the right wrist, sleeves pushed up. Fold the arms on the table, left forearm underneath, right forearm on top, a folded dry cloth between the forearms in the middle and under each hand (no bare skin of one arm on the other except at the clasps). Turn A and C so their clasps face up: the right forearm rests on both clasps near its elbow. Turn B so its clasp faces down onto bare left forearm skin near the elbow. Let the arms rest: no fingertips, no pressing. " + STILL + " All three record lead I (B upside down) with the arm's weight holding the contact: the straps' gains as in L8, and the noise against your newest L8 (fingertip) run.";
    /** cSite = the medial site of strap C (LEFT index), bSite = the lateral site of strap B (RIGHT index). */
    static String l12How(String cSite, String bSite) {
        return "Chest bare at the two sites only, a dry towel over the rest of the chest and the belly; long sleeves or the towel under the forearms, so no hand, wrist or arm touches bare chest skin or the other arm. Strap A on the left wrist. LEFT hand: fingers pointing across the chest, elbow out to the side, index fingertip on C's clasp holding C's pod on the chest at " + cSite + "; the left wrist with strap A rests on the towel out to the left. RIGHT hand crosses over: index fingertip on B's clasp holding B's pod at " + bSite + ", beside the left wrist, and the right thumb or middle fingertip on A's clasp. " + STILL
                + " A records lead I, B the chest at " + bSite + " against the right arm, C the chest at " + cSite + " against the left arm. With lead III from your newest L1, L7 or L9 run of the same day the card works out the Wilson chest leads: V = B - (2 I + III) / 3 and V = C - (III - I) / 3.";
    }
    /** What the copy with this letter records in a run; "" for an unknown run. */
    static String role(String r, String letter) {
        if (LeadPads.is(r)) return LeadPads.role(r, letter);      // 0.154.0 PADS
        if ("LB".equals(base(r))) {      // 0.136.0: the Bridge, lying down (A = LA - RA = I, B = Vk - RA, C = LL - LA = III); "LB" alone: the menu's generic texts. 13 Dec: the decided drawn-in bridge
            String v = lbSite(r);
            if ("A".equals(letter)) return "V2".equals(v) ? "I: left upper arm, band slid up to just below the armpit fold, pod turned toward your breastbone; right MIDDLE on the clasp"      // R3 (LB_V2)
                    : "I: left upper arm, band level with your nipple, pod turned toward your breastbone; right INDEX on the clasp";
            if ("B".equals(letter)) return (v.isEmpty() ? "Vk" : v) + " minus RA: pod taped at " + (v.isEmpty() ? "the site you pick" : v) + ", clasp up (towel with a hole for the clasp); right THUMB on the clasp";
            if ("C".equals(letter)) return "III: band closed, pod skin side DOWN, taped on the bare front of the left thigh where your left fingertips land, clasp up; LEFT INDEX + MIDDLE on the clasp";
            return "not used";
        }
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
        if ("L7".equals(r)) {      // 0.114.0: closure with no wires (a strap reads the skin under it minus the fingertip on its clasp: A LA - RA = I, B LL - RA = II, C LL - LA = III)
            if ("A".equals(letter)) return "I: left wrist, right fingertip on the clasp";
            if ("B".equals(letter)) return "II: left ankle, right fingertip on the clasp";
            if ("C".equals(letter)) return "III: left ankle beside B, left fingertip on the clasp";
            return "not used";
        }
        if ("L8".equals(r)) {      // 0.114.0: gain match, all three on lead I (A and C LA - RA = I, B RA - LA = minus I)
            if ("A".equals(letter)) return "I: left wrist, right fingertip on the clasp";
            if ("C".equals(letter)) return "I: left wrist beside A, right fingertip on the clasp";
            if ("B".equals(letter)) return "minus I: right wrist, left fingertip on the clasp";
            return "not used";
        }
        if ("L9".equals(r)) {      // 0.119.0: Goldberger aVF (C's clasp touched by both hands sits at w RA + (1 - w) LA: C = LL - that = III + w I)
            if ("A".equals(letter)) return "I: left wrist, right fingertip on the clasp";
            if ("B".equals(letter)) return "III: left ankle, left fingertip on the clasp";
            if ("C".equals(letter)) return "aVF: left ankle beside B, right and left fingertips together on the clasp";
            return "not used";
        }
        if ("L10".equals(r)) {     // 0.119.0: the floor (B = RL - LL, C = LL - RL: leg against leg, almost no ECG)
            if ("A".equals(letter)) return "I: left wrist, right fingertip on the clasp";
            if ("B".equals(letter)) return "floor: right ankle, clasp on bare left shin skin, no finger";
            if ("C".equals(letter)) return "floor: left ankle, clasp on bare right calf skin, no finger";
            return "not used";
        }
        if ("L11".equals(r)) {     // 0.119.0: lead I with the clasps resting on the other forearm (a limb carries its shoulder's potential)
            if ("A".equals(letter)) return "I: left wrist, clasp on bare right forearm skin";
            if ("C".equals(letter)) return "I: left wrist beside A, clasp on bare right forearm skin";
            if ("B".equals(letter)) return "minus I: right wrist, clasp on bare left forearm skin";
            return "not used";
        }
        if ("L12".equals(base(r))) {      // 0.119.0: chest leads with no wire (B = Vb - RA, C = Vc - LA, A = I)
            String b = pairB(r), c = pairC(r);
            if ("A".equals(letter)) return "I: left wrist on the towel, right fingertip (thumb or middle) on the clasp";
            if ("B".equals(letter)) return (b.isEmpty() ? "V4, V5 or V6" : b) + " minus RA: pod on the chest at " + (b.isEmpty() ? "the lateral site" : b) + ", held by a right fingertip (index) on the clasp";
            if ("C".equals(letter)) return (c.isEmpty() ? "V1, V2 or V3" : c) + " minus LA: pod on the chest at " + (c.isEmpty() ? "the medial site" : c) + ", held by a left fingertip (index) on the clasp";
            return "not used";
        }
        return "";
    }
    /** 0.114.0: true for a run whose straps all record the same lead (L8; 0.119.0: L11): the home copy shows the gain match (SixLead.sameLead) in place of the six-lead join. */
    static boolean sameLead(String r) { String b = base(r); return "L8".equals(b) || "L11".equals(b); }
    // was: static boolean isRun(String r) { if (r == null) return false; for (String k : RUNS) if (k.equals(r)) return true; return !site(r).isEmpty() || !pair(r).isEmpty() || !lbSite(r).isEmpty(); }      // 0.136.0: LBV1 .. LBV6      // 0.154.0 PADS (was)
    static boolean isRun(String r) { if (r == null) return false; for (String k : RUNS) if (k.equals(r)) return true; return !site(r).isEmpty() || !pair(r).isEmpty() || !lbSite(r).isEmpty() || LeadPads.is(r); }      // 0.136.0: LBV1 .. LBV6      // 0.154.0 PADS
    /** 0.119.0: true for the hands-only runs L9 to L12 (their own result cards, HandLeads). */
    static boolean isHandRun(String r) { String b = base(r); return "L9".equals(b) || "L10".equals(b) || "L11".equals(b) || "L12".equals(b); }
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
    static String chain(String self, boolean[] installed) { return chain(self, installed, ""); }

    /** 0.107.0: the same, only the copies the run uses (run "" = a plain TRI-GO: every installed copy). */
    static String chain(String self, boolean[] installed, String run) {
        if (BuildConfig.COPY_H) return "";      // 0.145.0 COPYH: copy H starts no other copy
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < PKGS.length; i++) {
            if (PKGS[i].equals(self)) continue;
            if (installed == null || i >= installed.length || !installed[i]) continue;
            if (!uses(run, LETTERS[i])) continue;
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

    static String pill(long at, long now, TimeZone tz) { return pill(at, now, tz, "", "", ""); }

    /** 0.107.0: the countdown pill. letters = the copies that start ("AC"; "" = all copies), fingers = LeadText.fingersLine ("" = none), status = the home copy's lines about the other copies, one per line ("" = none).
     *  "A and C start together at 21:45:30 · in 25 s  (tap to cancel)"; in the last FINGERS_S seconds the fingertip line comes first. */
    static final long FINGERS_S = 10L;
    static String pill(long at, long now, TimeZone tz, String letters, String fingers, String status) { return pill(at, now, tz, letters, fingers, status, ""); }
    /** 0.119.0: the same with the run's badge line under the head ("L9  ·  Hands only", RunNeeds.pillLine); "" = none (the 0.118.0 pill). */
    static String pill(long at, long now, TimeZone tz, String letters, String fingers, String status, String badge) {
        long s = (at - now + 999L) / 1000L;
        if (s < 0L) s = 0L;
        String who = letters == null || letters.isEmpty() ? "All copies" : names(letters);
        boolean one = letters != null && letters.length() == 1;
        String head = s <= FINGERS_S && fingers != null && !fingers.isEmpty()
                ? fingers + "\n" + who + (one ? " starts" : " start") + " in " + s + " s  (tap to cancel)"
                : who + (one ? " starts" : " start together") + " at " + clock(at, tz) + " · in " + s + " s  (tap to cancel)";
        if (badge != null && !badge.isEmpty()) head = head + "\n" + badge;
        return status == null || status.isEmpty() ? head : head + "\n" + status;
    }

    // ------------------------------------------------------------------ 0.107.0: the straps of a run
    static final String[] LETTERS = { "A", "B", "C" };
    /** The copies a run uses, in the order A, B, C ("AC"); "" for a plain TRI-GO (no run: every installed copy) or an unknown code. Follows role(): a copy whose role is "not used" is not in the run. */
    static String straps(String r) {
        if (r == null || r.isEmpty() || !isRun(r)) return "";
        StringBuilder sb = new StringBuilder();
        for (String l : LETTERS) { String ro = role(r, l); if (!ro.isEmpty() && !"not used".equals(ro)) sb.append(l); }
        return sb.toString();
    }
    /** True when the copy with this letter takes part (every copy in a plain TRI-GO). */
    static boolean uses(String r, String letter) {
        if (letter == null || letter.length() != 1 || !"ABC".contains(letter)) return false;
        String st = straps(r);
        return st.isEmpty() || st.contains(letter);
    }
    /** "A", "A and C", "A, B and C". */
    static String names(String letters) {
        if (letters == null || letters.isEmpty()) return "";
        int n = letters.length();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) { if (i > 0) sb.append(i == n - 1 ? " and " : ", "); sb.append(letters.charAt(i)); }
        return sb.toString();
    }
    /** The letters without one letter ("AC" without "A" = "C"). */
    static String without(String letters, String letter) { return letters == null ? "" : letter == null || letter.isEmpty() ? letters : letters.replace(letter, ""); }
    /** The letters of a chain of packages ("com.noop.mgecg.b,com.noop.mgecg.c" -> "BC"), in chain order. */
    static String lettersOf(String chain) {
        StringBuilder sb = new StringBuilder();
        if (chain == null || chain.isEmpty()) return "";
        for (String p : chain.split(",")) { String l = suffix(p.trim()); if (!"?".equals(l)) sb.append(l); }
        return sb.toString();
    }
    /** The letters in the order A, B, C. */
    static String sorted(String letters) { StringBuilder sb = new StringBuilder(); for (String l : LETTERS) if (letters != null && letters.contains(l)) sb.append(l); return sb.toString(); }
    /** The package of a copy letter, or "". */
    static String pkgOf(String letter) { for (int i = 0; i < LETTERS.length; i++) if (LETTERS[i].equals(letter)) return PKGS[i]; return ""; }
    /** The launcher name of a copy (build.gradle: "MG Heart", "MG Heart B", "MG Heart C"). */
    static String appName(String letter) { return "A".equals(letter) ? "MG Heart" : "MG Heart " + letter; }
    /** True when a lead packet of this run goes to the copy with this letter: a copy of the run, or the home copy (the tapped one, which shows the result). A plain or unknown run: every copy. */
    static boolean sendTo(String r, String letter, String homeLetter) {
        if (straps(r).isEmpty()) return true;
        return uses(r, letter) || (letter != null && letter.equals(homeLetter));
    }
    /** The strap position a run sets for the copy with this role: "Ankle L", "Ankle R", "Wrist"; "" = leave it as it is (the chest, or an unknown role). The names are EcgPage.POSITION's.
     *  0.136.0 (the Bridge roles only): "Bicep L" (left upper arm), "Chest V1" .. "Chest V6" (a pod taped at a chest site), "Thigh L" (left thigh). */
    static String positionFor(String role) {
        if (role == null) return "";
        String r = role.toLowerCase(Locale.UK);
        if (r.contains("left ankle")) return "Ankle L";
        if (r.contains("right ankle")) return "Ankle R";
        final String taped = "pod taped on the chest at v", taped13 = "pod taped at v";      // 0.136.0: only the Bridge role of B says "taped" (13 Dec: "pod taped at V<k>")
        int kt = r.indexOf(taped), kt13 = r.indexOf(taped13);
        if (kt >= 0) { int k = kt + taped.length(); char c = k < r.length() ? r.charAt(k) : ' '; return c >= '1' && c <= '6' ? "Chest V" + c : ""; }
        if (kt13 >= 0) { int k = kt13 + taped13.length(); char c = k < r.length() ? r.charAt(k) : ' '; return c >= '1' && c <= '6' ? "Chest V" + c : ""; }
        if (r.contains("left upper arm")) return "Bicep L";
        if (r.contains("left thigh")) return "Thigh L";
        if (r.contains("chest")) return "";
        if (r.contains("wrist")) return "Wrist";
        return "";
    }
    /** 0.107.0: the home copy gives up on copy k of its chain (0 = launched first) NO_ANSWER_MS after its launch. Copy 0 is launched FIRST_LAUNCH_MS after the tap; copy k by copy k-1, FORWARD_MS after that copy
     *  answered (answeredMs[k-1] > 0: when its first status arrived); a copy whose launcher never answered was never launched, so it is late as soon as its launcher is. */
    static final long NO_ANSWER_MS = 8000L, FIRST_LAUNCH_MS = 400L;
    static long answerDeadline(long tapMs, long[] answeredMs, int k) {
        if (k <= 0 || answeredMs == null || k > answeredMs.length) return tapMs + FIRST_LAUNCH_MS + NO_ANSWER_MS;
        long prev = answeredMs[k - 1];
        return prev > 0L ? prev + FORWARD_MS + NO_ANSWER_MS : answerDeadline(tapMs, answeredMs, k - 1);
    }
}
