package com.noop.mgecg;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

// FILE VERSION 0.123.0 (REV123 review, 8 Dec 2026): L1 and LS now name the cloth between the left wrist and the ankle in their own text (TriGo.runHow, POSTURE's protocol), so their
//   checklist asks for it and the pictures draw it; nothing here changed but this comment and the checklist's.
// FILE VERSION 0.123.0 (7 Dec 2026, LEADUX): NEW. Where every strap of a lead run goes, in one model read from the run's own words: the site of each strap and what touches its clasp come from
// TriGo.role (the same text the copies record and the packets carry), the posture and the cloth from TriGo.runHow. Nothing here is new information: it only gathers what TriGo and LeadText say, for the
// Lead runs page (the strap rows, the diagram of LeadDraw) and for the placement screen between the runs of a set ("Strap B: from the left ankle to the right wrist"). Pure Java (tested off the phone).
final class LeadPlace {
    private LeadPlace() { }

    static final int NONE = -1, LW = 0, RW = 1, LA = 2, RA = 3, CHEST = 4;
    static final String RIGHT = "RIGHT", LEFT = "LEFT", BOTH = "BOTH", SKIN = "SKIN", TOE = "TOE";
    /** Postures, from the run's wearing text. */
    static final int KNEE = 0, TABLE = 1, FOLDED = 2, LEGS = 3, CHESTHOLD = 4, SEATED = 5;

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
        if (w.contains("chest")) return CHEST;
        if (w.contains("left wrist")) return LW;
        if (w.contains("right wrist")) return RW;
        if (w.contains("left ankle")) return LA;
        if (w.contains("right ankle")) return RA;
        return NONE;
    }

    static String siteName(int site) { return site == LW ? "left wrist" : site == RW ? "right wrist" : site == LA ? "left ankle" : site == RA ? "right ankle" : site == CHEST ? "chest" : ""; }

    /** The plan of a run code (L1 .. L12, LS, L6V1 .. L6V6, L12a .. L12c). An unknown code gives a plan with no straps. */
    static Plan of(String run) {
        Plan p = new Plan();
        if (run == null || !TriGo.isRun(run)) return p;
        p.run = run; p.how = TriGo.runHow(run);
        String h = p.how;
        if (h.contains("Fold the arms on the table")) p.posture = FOLDED;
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
            if (s.site == CHEST) {
                if (!TriGo.pair(run).isEmpty()) s.chest = "B".equals(l) ? TriGo.pairB(run) : TriGo.pairC(run);
                else if (!TriGo.site(run).isEmpty()) s.chest = TriGo.site(run);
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
        String t = siteName(s.site);
        if (!s.besideOf.isEmpty()) t += ", beside " + s.besideOf;
        if (s.role.contains("on the towel")) t += ", on the towel";
        return t;
    }

    /** What touches the clasp: "RIGHT fingertip", "RIGHT and LEFT fingertips", "clasp on bare left shin", "wire to a foil on the left big toe", "RIGHT index fingertip". */
    static String touchText(Strap s) {
        if (s == null) return "";
        if (BOTH.equals(s.touch)) return "RIGHT and LEFT fingertips";
        if (SKIN.equals(s.touch)) return "clasp on bare " + s.skin;
        if (TOE.equals(s.touch)) return "wire to a foil on the left big toe";
        if (RIGHT.equals(s.touch) || LEFT.equals(s.touch)) return s.touch + (s.finger.isEmpty() ? "" : " " + s.finger) + " fingertip";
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
        return leadName;
    }

    /** The posture in a few words (the page's caption under the body map). */
    static String postureText(Plan p) {
        switch (p.posture) {
            case KNEE: return "sit, left ankle on the right knee";
            case TABLE: return "forearms crossed on the table";
            case FOLDED: return "arms folded on the table";
            case LEGS: return "legs out, crossed at the ankles";
            case CHESTHOLD: return "chest bare at two sites, towel";
            default: return "sit";
        }
    }

    /** The cloths of a run in words ("" = none named by its text). */
    static String clothText(Plan p) {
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
