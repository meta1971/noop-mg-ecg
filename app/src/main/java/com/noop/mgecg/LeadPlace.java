package com.noop.mgecg;

// FILE VERSION 0.154.0 (24 Dec 2026): (PADS) where the straps and pads go in the gel-pad runs, and their checklist.
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

// FILE VERSION 0.136.0 (13 Dec 2026, placement decided): LTH is the front of the left thigh (C's pod taped on top, skin side down); B's role "pod taped at V<k>" is the chest; the fingers INDEX / THUMB / MIDDLE /
//   INDEX + MIDDLE; supine(v): the drawn-in bridge (H10 module at the back, A level with the nipple, C on top of the thigh, B clasp up through a towel; the decided posture; V2 and the wired-only sites).
// FILE VERSION 0.136.0 (12 Dec 2026, part L): the Bridge runs LBV1 .. LBV6: sites LUA (left upper arm) and LTH (left thigh, the pod under it), posture SUPINE (on your back, one pillow, legs straight; read from
//   TriGo.runHow "Lie on your back"), B's chest site from TriGo.lbSite, the fingers "thumb" / "index" of the Bridge roles, and checklist(LBVk) with the lying-down items of the decided 4-device evening (H10 belt and
//   module, A mid-biceps, C pod skin side up under the thigh, B taped at V<k>, wet / clip / tape, the 4-minute wait, the arms, the 2 s fingertip press). Every older run's plan, row, text and checklist is unchanged.
// FILE VERSION 0.123.0 (REV123 review, 8 Dec 2026): L1 and LS now name the cloth between the left wrist and the ankle in their own text (TriGo.runHow, POSTURE's protocol), so their
//   checklist asks for it and the pictures draw it; nothing here changed but this comment and the checklist's.
// FILE VERSION 0.123.0 (7 Dec 2026, LEADUX): NEW. Where every strap of a lead run goes, in one model read from the run's own words: the site of each strap and what touches its clasp come from
// TriGo.role (the same text the copies record and the packets carry), the posture and the cloth from TriGo.runHow. Nothing here is new information: it only gathers what TriGo and LeadText say, for the
// Lead runs page (the strap rows, the diagram of LeadDraw) and for the placement screen between the runs of a set ("Strap B: from the left ankle to the right wrist"). Pure Java (tested off the phone).
final class LeadPlace {
    private LeadPlace() { }

    static final int NONE = -1, LW = 0, RW = 1, LA = 2, RA = 3, CHEST = 4, LUA = 5, LTH = 6;      // 0.136.0: LUA left upper arm, LTH left thigh (the pod under it)
    static final String RIGHT = "RIGHT", LEFT = "LEFT", BOTH = "BOTH", SKIN = "SKIN", TOE = "TOE";
    /** Postures, from the run's wearing text. */
    static final int KNEE = 0, TABLE = 1, FOLDED = 2, LEGS = 3, CHESTHOLD = 4, SEATED = 5, SUPINE = 6;      // 0.136.0: SUPINE, the Bridge runs

    /** One strap of a run. */
    static final class Strap {
        String letter = "", role = "", lead = "", touch = "", skin = "", finger = "", chest = "", besideOf = "";
        int site = NONE;
    }

    /** One run: its straps (A, B, C order), its posture and its cloths. */
    static final class Plan {
        String run = "", how = "";
        int posture = SEATED;
        final List<Strap> straps = new ArrayList<>();
        boolean clothWristAnkle, clothForearms, towel, clothWristChest, lapCloth, toe;
        final List<String> notes = new ArrayList<>();      // where the role text and the wearing text say it differently (the second strap on a limb takes its place beside the first)
        Strap get(String letter) { for (Strap s : straps) if (s.letter.equals(letter)) return s; return null; }
        boolean uses(String hand) { for (Strap s : straps) if (hand.equals(s.touch) || (BOTH.equals(s.touch) && (RIGHT.equals(hand) || LEFT.equals(hand)))) return true; return false; }
    }

    /** The limb or the chest under a strap, from its role text ("I: left wrist, right fingertip on the clasp" -> LW). */
    static int siteOf(String role) {
        String w = LeadText.where(role).toLowerCase(Locale.UK);
        if (w.contains("chest") || w.contains("pod taped at v")) return CHEST;      // 13 Dec: the Bridge role of B says "pod taped at V<k>"
        if (w.contains("left wrist")) return LW;
        if (w.contains("right wrist")) return RW;
        if (w.contains("left ankle")) return LA;
        if (w.contains("right ankle")) return RA;
        if (w.contains("left upper arm")) return LUA;      // 0.136.0
        if (w.contains("left thigh")) return LTH;
        return NONE;
    }

    static String siteName(int site) { return site == LW ? "left wrist" : site == RW ? "right wrist" : site == LA ? "left ankle" : site == RA ? "right ankle" : site == CHEST ? "chest" : site == LUA ? "left upper arm" : site == LTH ? "left thigh" : ""; }

    /** The plan of a run code (L1 .. L12, LS, L6V1 .. L6V6, L12a .. L12c). An unknown code gives a plan with no straps. */
    static Plan of(String run) {
        Plan p = new Plan();
        if (run == null || !TriGo.isRun(run)) return p;
        p.run = run; p.how = TriGo.runHow(run);
        String h = p.how;
        if (h.startsWith("Lie on your back")) p.posture = SUPINE;      // 0.136.0
        else if (h.contains("Fold the arms on the table")) p.posture = FOLDED;
        else if (h.contains("forearms crossed on the table")) p.posture = TABLE;
        else if (h.contains("crossed at the ankles")) p.posture = LEGS;
        else if (h.startsWith("Chest bare")) p.posture = CHESTHOLD;
        else if (h.contains("ankle resting on the right knee")) p.posture = KNEE;
        else p.posture = SEATED;
        p.clothWristAnkle = h.contains("cloth between the left wrist and the ankle") || h.contains("cloth between wrist and ankle") || h.contains("cloth between the wrist and the ankle");
        p.clothForearms = h.contains("dry cloth between the forearms");
        p.towel = h.contains("dry towel");
        p.clothWristChest = "L6".equals(TriGo.base(run)) && h.contains("chest") && (h.contains("(cloth between)") || h.contains("Cloth between the left wrist"));
        p.lapCloth = h.contains("hands in the lap on cloth");
        for (String l : TriGo.LETTERS) {
            String role = TriGo.role(run, l);
            if (!LeadText.used(role)) continue;
            Strap s = new Strap();
            s.letter = l; s.role = role; s.lead = LeadText.leadName(role); s.site = siteOf(role); s.touch = LeadText.hand(role); s.skin = LeadText.skinPart(role);
            String w = LeadText.where(role);
            int k = w.indexOf("beside "); if (k >= 0 && k + 7 < w.length()) s.besideOf = String.valueOf(w.charAt(k + 7));
            if (role.contains("(index)")) s.finger = "index"; else if (role.contains("(thumb or middle)")) s.finger = "thumb or middle";
            else if (role.contains("right THUMB")) s.finger = "thumb"; else if (role.contains("right INDEX")) s.finger = "index"; else if (role.contains("right MIDDLE")) s.finger = "middle";      // 0.136.0 (13 Dec placement): the Bridge roles
            else if (role.contains("LEFT INDEX + MIDDLE")) s.finger = "index + middle";
            if (s.site == CHEST) {
                if (!TriGo.pair(run).isEmpty()) s.chest = "B".equals(l) ? TriGo.pairB(run) : TriGo.pairC(run);
                else if (!TriGo.site(run).isEmpty()) s.chest = TriGo.site(run);
                else if (!TriGo.lbSite(run).isEmpty()) s.chest = TriGo.lbSite(run);      // 0.136.0
                else if (LeadPads.chest(run)) s.chest = LeadPads.site(run);      // 0.154.0 PADS
                else if ("L12".equals(run)) s.chest = "B".equals(l) ? "V4, V5 or V6" : "V1, V2 or V3";
                else s.chest = "V1 to V6, you pick";
            }
            if (TOE.equals(s.touch)) p.toe = true;
            if (s.besideOf.isEmpty() && s.site != CHEST) for (Strap o : p.straps) if (o.site == s.site && (h.contains("side by side") || h.contains(" beside "))) { s.besideOf = o.letter; p.notes.add(l + ": the role says only '" + siteName(s.site) + "'; the wearing text puts it beside " + o.letter); break; }
            p.straps.add(s);
        }
        return p;
    }

    /** "left wrist", "left ankle, beside B", "chest at V4", "left wrist, on the towel". */
    static String siteText(Strap s) {
        if (s == null) return "";
        if (s.site == CHEST) return "chest at " + s.chest;
        if (s.site == LTH) return "front of the left thigh";      // 0.136.0 (13 Dec placement: C's pod taped on top, skin side down)
        String t = siteName(s.site);
        if (!s.besideOf.isEmpty()) t += ", beside " + s.besideOf;
        if (s.role.contains("on the towel")) t += ", on the towel";
        return t;
    }

    /** What touches the clasp: "RIGHT fingertip", "RIGHT and LEFT fingertips", "clasp on bare left shin", "wire to a foil on the left big toe", "RIGHT index fingertip". */
    static String touchText(Strap s) {
        if (s == null) return "";
        if ("PAD".equals(s.touch)) return LeadPads.padShort(s.role);      // 0.154.0 PADS
        if (BOTH.equals(s.touch)) return "RIGHT and LEFT fingertips";
        if (SKIN.equals(s.touch)) return "clasp on bare " + s.skin;
        if (TOE.equals(s.touch)) return "wire to a foil on the left big toe";
        if ("thumb".equals(s.finger)) return s.touch + " thumb";      // 0.136.0: A in the Bridge runs
        if (RIGHT.equals(s.touch) || LEFT.equals(s.touch)) return s.touch + (s.finger.isEmpty() ? "" : " " + s.finger) + (s.finger.contains("+") ? " fingertips" : " fingertip");
        return "";
    }

    /** The strap rows of the page: { letter, lead ("lead I"), site, touch }, A, B, C order, the run's straps only. */
    static List<String[]> rows(String run) {
        List<String[]> out = new ArrayList<>();
        for (Strap s : of(run).straps) out.add(new String[] { s.letter, rowLead(s.lead), siteText(s), touchText(s) });
        return out;
    }

    /** The lead as the strap row says it, short enough for its column: "lead I", "lead −III", "lead aVF", "floor", "chest". */
    static String rowLead(String leadName) {
        if (leadName == null) return "";
        if (leadName.startsWith("minus lead ")) return "lead −" + leadName.substring(11);
        if (leadName.startsWith("no lead")) return "floor";
        if (leadName.equals("the chest lead")) return "chest";
        if (leadName.equals("the Lewis lead")) return "Lewis";      // 0.154.0 PADS
        return leadName;
    }

    /** The posture in a few words (the page's caption under the body map). */
    static String postureText(Plan p) {
        // was: if (LeadPads.chest(p.run)) return "on your back, one pillow, hands relaxed";      // 0.154.0 PADS      // 0.155.0 CHEST3 (was)
        if (LeadPads.handsOff(p.run)) return "on your back, one pillow, hands relaxed";      // 0.154.0 PADS      // 0.155.0 CHEST3
        switch (p.posture) {
            case KNEE: return "sit, left ankle on the right knee";
            case TABLE: return "forearms crossed on the table";
            case FOLDED: return "arms folded on the table";
            case LEGS: return "legs out, crossed at the ankles";
            case CHESTHOLD: return "chest bare at two sites, towel";
            case SUPINE: return "on your back, one pillow, left arm drawn in";      // 0.136.0 (13 Dec placement)
            default: return "sit";
        }
    }

    /** The cloths of a run in words ("" = none named by its text). */
    static String clothText(Plan p) {
        // was: if (LeadPads.chest(p.run)) return "";      // 0.154.0 PADS      // 0.155.0 CHEST3 (was)
        if (LeadPads.handsOff(p.run)) return "";      // 0.154.0 PADS      // 0.155.0 CHEST3
        if (p.posture == SUPINE) return "dry towel over the chest, B's clasp through its hole; cloth under the drawn-in left upper arm; towel under the right elbow";      // 0.136.0 (13 Dec placement)
        List<String> l = new ArrayList<>();
        if (p.clothWristAnkle) l.add("dry cloth between the left wrist and the ankle");
        if (p.clothForearms) l.add("folded dry cloth between the forearms");
        if (p.towel) l.add("dry towel over the chest and belly");
        if (p.clothWristChest) l.add("cloth between the left wrist and the chest");
        if (p.lapCloth) l.add("hands in the lap on cloth");
        return String.join("; ", l);
    }

    // ------------------------------------------------------------------ the protocol posture (POSTURE report, 7 Dec 2026, PROTOCOL 1-6), shown before the Start: a checklist, not a sensor gate
    /** The checklist of a run: the seat, the legs, the arms, the skin contacts that must not happen, the breathing. The ankle-across-the-knee items only for the runs sat that way; the cloth over the shin
     *  only where the run's own text names one (since REV123 L1 and LS name it, as L7 and L9 do). */
    static List<String> checklist(String run) {
        Plan p = of(run); List<String> out = new ArrayList<>();
        if (p.straps.isEmpty()) return out;
        if (LeadPads.is(run)) return LeadPads.checklist(run);      // 0.154.0 PADS
        if (p.posture == SUPINE) { out.addAll(supine(TriGo.lbSite(run))); return out; }      // 0.136.0: the Bridge runs lie down: no chair
        out.add("Firm upright chair, hips to the back, back against the backrest; no sofa, no leaning on a table or the knees");
        if (p.posture == KNEE) {
            boolean wrist = false, both = false; int ankle = 0;
            for (Strap s : p.straps) { if (s.site == LW) wrist = true; if (BOTH.equals(s.touch)) both = true; if (s.site == LA) ankle++; }
            out.add("Right foot flat on the floor, not raised on a chair");
            out.add("Left ankle across the right knee, " + (ankle > 1 ? "the ankle straps pod up" : "the ankle strap pod up") + " (checked at seconds 16 to 26)");
            if (wrist) out.add(p.clothWristAnkle ? "Left forearm on a dry folded cloth over the shin" : "Left wrist and forearm off the leg's bare skin");
            out.add("Bare skin must not touch: the left hand, wrist or forearm with either leg; the right forearm with the left arm; the two hands with each other" + (both ? " (except on C's clasp)" : "")
                    + "; an ankle clasp with the right knee" + (ankle > 1 ? "; the two ankle clasps with each other" : ""));
        } else out.add("Arms and legs as the pictures show (How to sit, in full, has every word of the run)");
        out.add("Keep still from the start to second 26; quiet breathing, no breath hold, no talking");
        return out;
    }

    /** 0.136.0: the lying-down checklist of a Bridge run at chest site v. 13 Dec: the decided drawn-in bridge (clasp on the pod; ergo2/solution.md section 3). */
    static List<String> supine(String v) {
        List<String> out = new ArrayList<>();
        String where = TriGo.lbWhere(v);
        if (!v.isEmpty() && !TriGo.lbWireFree(v)) out.add(TriGo.LB_WIRED + " (tonight's drawn-in bridge is set up for V3 and V2)");
        out.add("On your back on a bed, one pillow under the head, legs straight; shorts on");
        out.add("H10: its belt turned so the module sits at the BACK just left of the spine (or taken off); copy A records it");
        out.add("V2".equals(v) ? "Strap A on the left upper arm, band slid up to just below the armpit fold, pod turned toward your breastbone" : "Strap A on the left upper arm, band level with your nipple, pod turned toward your breastbone");
        out.add("Strap C off the ankle, band closed: pod skin side DOWN, taped on the bare front of the left thigh where your left fingertips land, clasp up (checked at seconds 16 to 26)");
        out.add("Strap B taped at " + (where.isEmpty() ? "the site you pick" : where) + ": skin wet, hair clipped, plaster or micropore over the pod; clasp up through a dry towel with a hole for the clasp");
        out.add("Before the first LB run: wait 4 minutes after taping");
        out.add("Left upper arm drawn in on a cloth, elbow on your lower ribs; LEFT index + middle fingertips on C's clasp");
        out.add("V2".equals(v) ? "Right elbow on a towel; RIGHT thumb on B's clasp, RIGHT middle finger on A's clasp; skip this run if it strains" : "Right elbow on a towel; RIGHT thumb on B's clasp, RIGHT index on A's clasp (slide A's band until its clasp is under your index)");
        out.add("In the first 10 s press all fingertips firmly for 2 s (the clock marker), then relax");
        out.add("No other skin on any clasp or pod");
        out.add("Keep still from the start to second 26; quiet breathing, no breath hold, no talking");
        return out;
    }

    // ------------------------------------------------------------------ the placement screen between the runs of a set
    /** What to move from run `from` to run `to`, one line a strap ("Strap B: from the left ankle to the right wrist"); "The straps stay where they are." when nothing moves. from "" = the first run of a set. */
    static List<String> moves(String from, String to) {
        List<String> out = new ArrayList<>();
        Plan a = of(from), b = of(to);
        for (Strap t : b.straps) {
            Strap f = a.get(t.letter);
            if (f == null) out.add("Strap " + t.letter + ": on the " + siteText(t));
            else if (f.site != t.site || !f.chest.equals(t.chest) || !f.besideOf.equals(t.besideOf)) out.add("Strap " + t.letter + ": from the " + siteText(f) + " to the " + siteText(t));
        }
        for (Strap f : a.straps) if (b.get(f.letter) == null) out.add("Strap " + f.letter + " is not used in " + TriGo.base(to) + ": leave it on");
        if (out.isEmpty()) out.add("The straps stay where they are.");
        return out;
    }

    /** The spoken placement cue: "Next, L8. Strap B to the right wrist. Strap C to the left wrist, beside A." (only the straps that move). */
    static String movesSpoken(String from, String to) {
        StringBuilder sb = new StringBuilder("Next, " + TriGo.base(to) + ".");
        Plan a = of(from), b = of(to);
        int n = 0;
        for (Strap t : b.straps) {
            Strap f = a.get(t.letter);
            if (f == null || f.site != t.site || !f.chest.equals(t.chest) || !f.besideOf.equals(t.besideOf)) { sb.append(" Strap ").append(t.letter).append(" to the ").append(siteText(t)).append('.'); n++; }
        }
        if (n == 0) sb.append(" The straps stay where they are.");
        return sb.toString();
    }
}
