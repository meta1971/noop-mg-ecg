package com.noop.mgecg;

// FILE VERSION 0.154.0 (24 Dec 2026): (PADS) what the gel-pad runs need.
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

// FILE VERSION 0.136.0 (12 Dec 2026, part L): the Bridge runs LBV1 .. LBV6 and the menu code LB: HANDS (no wire), with the H10, the bed, towels, tape and water; pillLine names the chest site ("LB V2  ·  Hands only").
// FILE VERSION 0.127.0 (9 Dec 2026, review fixes L2): the row 'L2   R2 ladder meter numbers' needs only the numbers written down.
// FILE VERSION 0.127.0 (9 Dec 2026): the Scale lab's new rows: held-level run (the old phone's cable on T-S and the DC meter across it) and its numbers, the R2 ladder
//   (the cell rig with the 47 + 56 + 220 ohm chain and two jumpers), the off-skin gate (a 1 Mohm resistor, strap off the wrist); the strap corners card is results only.
// FILE VERSION 0.123.0 (REV123 review, 8 Dec 2026): what-it-needs texts follow the runs' own texts: L1 / LS a dry cloth between the wrist and the ankle, L3 / L8 a folded dry cloth
//   (TriGo.runHow, POSTURE's protocol), L4 names strap C (it records lead I beside A). Kinds, badges and order unchanged.
// FILE VERSION 0.119.0 (6 Dec 2026): NEW. What a run needs, one helper for every list that offers runs: HANDS ("Hands only": straps, fingertips or bare skin, a cloth where the run says), WIRE ("Needs a wire + foil": a T clip
// on a clasp, a wire and a foil on the toe or chest) and KIT ("Needs meter / cable / resistors": the Scale lab rig, the old phone's audio cable, the divider, the cell, the meter). of(code) for the lead runs (L1 .. L12,
// LS, L6V1 .. L6V6, L12a .. L12c, "12" = the wired 12-lead session, "12H" = its no-wire path), the guided Lab tests A .. G and T (TRI-GO); lab(title) classifies a Scale lab row from its own title (the rows were read
// one by one: every one of them uses the old or this phone's audio cable, the meter, the divider or the cell, or only saves files for those runs; the strap board only shows results). grouped() puts the hands-only
// runs first. Pure Java (tested off the phone).
final class RunNeeds {
    private RunNeeds() { }

    static final int NONE = -1, HANDS = 0, WIRE = 1, KIT = 2;
    static final String HANDS_LABEL = "Hands only", WIRE_LABEL = "Needs a wire + foil", KIT_LABEL = "Needs meter / cable / resistors";

    /** What one run needs: its kind, the badge text and one line of what to have ready ("" = nothing beyond the straps). */
    static final class Need {
        final int kind; final String label, need;
        Need(int kind, String need) { this.kind = kind; this.label = kind == HANDS ? HANDS_LABEL : kind == WIRE ? WIRE_LABEL : kind == KIT ? KIT_LABEL : ""; this.need = need == null ? "" : need; }
        boolean shown() { return kind != NONE; }
        /** "Hands only  ·  you need: all three straps, a dry cloth"; "" for NONE. */
        String line() { return kind == NONE ? "" : need.isEmpty() ? label : label + "  ·  you need: " + need; }
    }

    static final Need UNKNOWN = new Need(NONE, "");

    /** The need of a lead run or a Lab test code. Unknown codes: NONE (no badge). */
    static Need of(String code) {
        if (code == null) return UNKNOWN;
        String c = code.trim();
        if (!TriGo.site(c).isEmpty()) return new Need(WIRE, "strap A's T clip, a wire and a foil on the left big toe; strap B with its pod on the chest at " + TriGo.site(c));
        if (!TriGo.pair(c).isEmpty()) return of("L12");
        if (LeadPads.is(c)) return new Need(WIRE, LeadPads.need(c));      // 0.154.0 PADS
        if (!TriGo.lbSite(c).isEmpty() || "LB".equals(c)) return new Need(HANDS, "all three straps and the Polar H10; a bed, one pillow, shorts, a dry towel with a hole for B's clasp, a cloth, a second towel, tape (plaster or micropore) for B and C, and water; the skin at "
                + (TriGo.lbSite(c).isEmpty() ? "the chest site" : TriGo.lbSite(c)) + " wet, hair clipped");      // 0.136.0
        switch (c) {
            case "L1": return new Need(HANDS, "straps A and C; sit with the left ankle on the right knee; a dry cloth between the wrist and the ankle");
            case "L2": return new Need(HANDS, "straps B and C on the left ankle");
            case "L3": return new Need(HANDS, "straps A and B, a table, a folded dry cloth");
            case "LS": return new Need(HANDS, "straps A and B; sit with the left ankle on the right knee; a dry cloth between the wrist and the ankle");
            case "L7": return new Need(HANDS, "all three straps, a dry cloth between the wrist and the ankle");
            case "L8": return new Need(HANDS, "all three straps, a table, a folded dry cloth");
            case "L9": return new Need(HANDS, "all three straps, a dry cloth between the wrist and the ankle");
            case "L10": return new Need(HANDS, "all three straps, bare lower legs (shorts, or trousers and socks pushed up)");
            case "L11": return new Need(HANDS, "all three straps, a table, sleeves pushed up, a folded dry cloth");
            case "L12": return new Need(HANDS, "all three straps, a dry towel, the chest bare at the two sites, an L1, L7 or L9 run of the same day");
            case "12H": return new Need(HANDS, "all three straps, a dry towel; runs L9 (or L1 / L7) and L12a to L12c");
            case "L4": return new Need(WIRE, "straps A and C; strap A's T clip, a wire and a foil on the left big toe");
            case "L5": return new Need(WIRE, "strap A's T clip, a wire and a foil on the left big toe; a dry cloth");
            case "L6": return new Need(WIRE, "strap A's T clip, a wire and a foil on the left big toe; strap B with its pod on the chest");
            case "12": return new Need(WIRE, "strap A's T clip, a wire and a foil on the left big toe; strap B on the chest; a cuff");
            case "A": case "B": case "C": case "D": case "E": case "F": return new Need(HANDS, "one strap, two right-hand fingertips on its clasp, a table");
            case "G": return new Need(HANDS, "one strap, a bed or a mat to lie on");
            case "T": return new Need(HANDS, "the straps of the copies, fingertips on the clasps");
            case "S": return new Need(KIT, "the Scale lab rig: audio cable, foil, divider or meter (see each row)");
            default: return UNKNOWN;
        }
    }

    /** The badge of a run code alone ("Hands only"); "" for an unknown code. */
    static String badge(String code) { return of(code).label; }

    /** The line of the countdown pill: "L9  ·  Hands only"; "" for no run or an unknown code. */
    static String pillLine(String run) {
        if (run == null || run.isEmpty()) return "";
        Need n = of(run);
        if (!n.shown()) return "";
        return TriGo.base(run) + (TriGo.site(run).isEmpty() ? "" : " " + TriGo.site(run)) + (TriGo.pair(run).isEmpty() ? "" : " " + TriGo.pairText(run)) + (TriGo.lbSite(run).isEmpty() ? "" : " " + TriGo.lbSite(run)) + "  ·  " + n.label;
    }

    /** The codes with HANDS first, then WIRE, then KIT, then the rest; the order inside a group is kept. */
    static List<String> grouped(String[] codes) {
        List<String> out = new ArrayList<>();
        if (codes == null) return out;
        for (int k : new int[] { HANDS, WIRE, KIT, NONE }) for (String c : codes) if (of(c).kind == k) out.add(c);
        return out;
    }

    /** The heading of a group in a run list. */
    static String groupHead(int kind) { return kind == HANDS ? "HANDS ONLY, NO WIRE" : kind == WIRE ? "NEEDS A WIRE + FOIL" : kind == KIT ? "NEEDS METER / CABLE / RESISTORS" : ""; }

    // ------------------------------------------------------------------ the Scale lab rows, classified from their own titles
    static final String CABLE = "the old phone, its audio cable on the clasp contact and the foil on the LEFT index fingertip";
    static final String DIRECT = "this phone's audio cable on the clasp contact and the foil on the LEFT index fingertip";

    /** The need of a Scale lab row from its title (the words after any tick mark and number). Every row there uses the rig; the strap board only shows results (NONE). */
    static Need lab(String title) {
        String t = title == null ? "" : title.toLowerCase(Locale.UK);
        if (t.contains("straps a / b / c") || t.contains("strap corners")) return UNKNOWN;                                             // results only, nothing to wire
        if (t.contains("held-level") && t.contains("numbers")) return new Need(KIT, "the DC meter's readings of the last held-level run, as written down");      // 0.127.0
        if (t.contains("held-level")) return new Need(KIT, "the old phone and its cable (tip T on the clasp, sleeve S on the finger foil), the DC meter on 200 mV across T-S");
        if (t.contains("r2 ladder") && t.contains("numbers")) return new Need(KIT, "the meter numbers of the last ladder run, as written down");      // 0.127.0 L2
        if (t.contains("r2 ladder")) return new Need(KIT, "the cell, switch, R1, the 47 + 56 + 220 ohm chain with two jumpers, the T clip on the clasp and the foil; the meter for CELL, R1, each section and the OFFSET");
        if (t.contains("off-skin")) return new Need(KIT, "the strap off the wrist, a 1 Mohm resistor from the clasp contact to foil taped on the back pad");
        if (t.contains("save") || t.contains("export")) return new Need(KIT, "nothing now: this saves the sound files for the cable runs");
        if (t.contains("meter run") || t.startsWith("m1")) return new Need(KIT, "a DC meter on 200 mV across the two lead ends, " + CABLE);
        if (t.contains("meter numbers")) return new Need(KIT, "the DC meter's readings of the last meter run");
        if (t.contains("meter number")) return new Need(KIT, "a meter with an AC millivolt range (the DT832 has none)");
        if (t.contains("meter calibration") || t.contains("meter")) return new Need(KIT, "a meter with an AC millivolt range, the cable on the meter (not on the strap)");
        if (t.contains("cell steps")) return new Need(KIT, "the cell, switch, R1 and R2, the T clip on the clasp and the foil; the meter for CELL and OFFSET");
        if (t.contains("audio ladder")) return new Need(KIT, "the divider of Part 2A and a phone output that passes DC");
        if (t.contains("floor only")) return new Need(KIT, "the divider wiring of Part 3, no source");
        if (t.contains("wiring check") || t.contains("direct tones") || t.contains("ecg scenarios") || t.contains("af replay")) return new Need(KIT, DIRECT);
        if (t.contains("wire check")) return new Need(KIT, "the audio cable on the strap contacts and the foil");
        return new Need(KIT, CABLE);      // steps 4 to 7, rhythm replay, the quick ticks, the gate and the response runs: the old phone plays through the cable
    }
}
