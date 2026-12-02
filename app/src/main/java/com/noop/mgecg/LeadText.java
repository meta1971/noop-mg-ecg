package com.noop.mgecg;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

// FILE VERSION 0.104.0 (1 Dec 2026): NEW. The words of the lead-run screens: what each strap does in a run (for the run sheet) and the lines of the result card (from the packets and SixLead.Result).
// Pure Java (tested off the phone). Plain wording; nothing here is a diagnosis.
final class LeadText {
    private LeadText() { }

    /** The sentence of the 10 s check, "" when all is well. contactOk = the fingers are on; live = +1 / -1 / 0 (not known yet); expected = +1 / -1 / 0 (no expectation). */
    static String check(String letter, String role, boolean contactOk, int live, int expected) {
        String lead = leadName(role);
        if (!contactOk) return "Strap " + letter + ": no contact for " + lead + ": " + where(role);
        if (live == 0) return expected == 0 ? "" : "Strap " + letter + ": no steady beats yet for " + lead + ": keep still, check the contact";
        if (expected != 0 && live != expected) return "Strap " + letter + ": R points the wrong way for " + lead + ": check which hand touches the clasp";
        return "";
    }

    /** "lead III", "minus lead III", "the chest lead": the lead a role text names. */
    static String leadName(String role) {
        String l = SixLead.leadOf(role);
        if (l.isEmpty()) return "this lead";
        if (l.startsWith("V")) return "the chest lead";
        return l.startsWith("-") ? "minus lead " + l.substring(1) : "lead " + l;
    }

    /** The wearing part of a role text ("I: left wrist, right fingertip on the clasp" -> "left wrist, right fingertip on the clasp"). */
    static String where(String role) { int k = role == null ? -1 : role.indexOf(": "); return k < 0 ? (role == null ? "" : role) : role.substring(k + 2); }

    /** True when the copy with this role records a lead in the run (its role is neither empty nor "not used"). */
    static boolean used(String role) { return role != null && !role.isEmpty() && !"not used".equals(role); }

    /** The cue line of a running lead run. */
    static String cue(String run, String letter, String role, long leftMs, String problem) {
        long s = Math.max(0L, (leftMs + 999L) / 1000L);
        if (!used(role)) return String.format(Locale.UK, "%s  \u00b7  strap %s is not used in this run  \u00b7  stops by itself in %d:%02d", TriGo.base(run), letter, s / 60, s % 60);
        String base = String.format(Locale.UK, "%s  ·  strap %s records %s  ·  stops by itself in %d:%02d", TriGo.base(run), letter, leadName(role), s / 60, s % 60);
        return problem == null || problem.isEmpty() ? base : problem;
    }

    /** The runs of the main-screen sheet, in its order. "12" stands for the chest runs (the 12-lead screen). */
    static final String[] MENU = { "L1", "L5", "L3", "LS", "12" };

    static String menuTitle(String code) {
        if ("L1".equals(code)) return "Six leads: wrist + ankle";
        if ("L5".equals(code)) return "Six leads + closure test (three straps)";
        if ("L3".equals(code)) return "Twin test: two straps on one lead";
        if ("LS".equals(code)) return "Swap test";
        if ("12".equals(code)) return "Chest leads: the 12-lead session";
        return TriGo.runTitle(code);
    }

    static String menuWhy(String code) {
        if ("L1".equals(code)) return "Two straps measure leads I and III; II, aVR, aVL and aVF are worked out from them.";
        if ("L5".equals(code)) return "Three straps measure I, II and III together, so I + III can be set against II and the straps against each other.";
        if ("L3".equals(code)) return "Both straps measure lead I at once (one of them upside down): shows how well two straps agree.";
        if ("LS".equals(code)) return "Run L1 again with strap B on the ankle in place of C: shows what belongs to the strap and what to the place.";
        if ("12".equals(code)) return "Seven runs with a chest strap at V1 to V6, with cuff readings before and after.";
        return "";
    }

    /** One line per strap of a run: "Strap A  ·  lead I  ·  left wrist, right fingertip on the clasp", or "Strap B  ·  not used". */
    static List<String> straps(String run) {
        List<String> out = new ArrayList<>();
        for (String l : new String[] { "A", "B", "C" }) {
            String r = TriGo.role(run, l);
            if (r.isEmpty()) continue;
            out.add("not used".equals(r) ? "Strap " + l + "  ·  not used" : "Strap " + l + "  ·  " + leadName(r) + "  ·  " + where(r));
        }
        return out;
    }

    static String lengthLine(int stopS) { return "All copies start together 30 s after the tap and stop by themselves after " + TriGo.lenText(stopS) + "."; }

    private static String uv(double v) { return Double.isNaN(v) ? "-" : String.format(Locale.UK, "%+.0f uV", v); }

    /** "Strap B reads 3 % larger than A" from a gain ratio (b against a); "" when the ratio is not usable. */
    static String gainLine(String b, String a, double ratio) {
        if (Double.isNaN(ratio) || Double.isInfinite(ratio) || ratio <= 0.2 || ratio >= 5.0 || a == null || b == null || a.isEmpty() || b.isEmpty()) return "";
        double pct = (ratio - 1.0) * 100.0;
        if (Math.abs(pct) < 0.5) return "Strap " + b + " reads the same size as " + a;
        return String.format(Locale.UK, "Strap %s reads %.0f %% %s than %s", b, Math.abs(pct), pct > 0 ? "larger" : "smaller", a);
    }

    /** One line per packet: what the strap recorded. */
    static String packetLine(LeadPacket p) {
        return String.format(Locale.UK, "Strap %s  ·  %s  ·  %d clean beats  ·  %.0f a minute  ·  noise %.0f uV  ·  contact %.0f %%  ·  R points %s",
                p.letter, leadName(p.role), p.cleanBeats, p.hr, p.noiseUv, 100.0 * p.leadOnShare, p.rSign > 0 ? "up" : p.rSign < 0 ? "down" : "neither way");
    }

    private static String letterOf(LeadPacket[] ps, String[] lead, String want) {
        if (lead == null) return "";
        for (int i = 0; i < ps.length && i < lead.length; i++) if (ps[i] != null && want.equals(lead[i])) return ps[i].letter;
        return "";
    }

    /** 0.104.0: the frontal axis shown to the user: SixLead.Result.axisPqDeg (baseline just before the QRS, -80..-60 ms); axisDeg (baseline -150..-100 ms, on this user's P wave) only when the first is missing. */
    static double axisShown(SixLead.Result r) { return r == null ? Double.NaN : !Double.isNaN(r.axisPqDeg) ? r.axisPqDeg : r.axisDeg; }

    /** 0.104.0: true when the six limb leads come from only TWO limb packets (no closure: the third limb lead is worked out, the timing between the two measured leads is an assumption). */
    static boolean twoStrap(SixLead.Result r) { return r != null && r.leads != null && r.leads.containsKey("II") && !r.closure; }

    /** 0.104.0: the plain-words sentence of a two-strap result ("" for a three-strap closure result): which leads are approximate and why, and which run measures lead II directly. */
    static String twoStrapNote(SixLead.Result r) {
        if (!twoStrap(r)) return "";
        String d = "II";
        if (r.kind != null) for (String l : new String[] { "I", "II", "III" }) if ("derived".equals(r.kind.get(l))) d = l;
        return "Two straps only: lead " + d + ", aVR, aVL, aVF and the axis are approximate, because the two straps' clocks cannot fix the timing between leads. "
                + ("II".equals(d) ? "The three-strap closure run (L5) measures lead II directly." : "The three-strap closure run (L5) measures leads I, II and III directly.");
    }

    /** The measured lines of the result card (after the per-strap lines): R of I / II / III, axis, matched beats, clock offsets, closure and gains, twin figures. Empty when nothing was joined. */
    static List<String> resultLines(LeadPacket[] ps, SixLead.Result r) {
        List<String> out = new ArrayList<>();
        if (ps == null || r == null || ps.length < 2) return out;
        boolean six = r.leads != null && r.leads.containsKey("II");
        if (six) {
            out.add("R wave  ·  I " + uv(r.rI) + "  ·  II " + uv(r.rII) + "  ·  III " + uv(r.rIII));
            double ax = axisShown(r);      // 0.104.0: the axis with the baseline just before the QRS (axisPqDeg); axisDeg's baseline window sits on the P wave and goes to the log only
            if (!Double.isNaN(ax)) out.add(String.format(Locale.UK, twoStrap(r) ? "Axis in the frontal plane  ·  about %.0f degrees (approximate)" : "Axis in the frontal plane  ·  %.0f degrees", ax));
            String two = twoStrapNote(r); if (!two.isEmpty()) out.add(two);
        } else if (!Double.isNaN(r.rI)) out.add("R wave  ·  I " + uv(r.rI));
        if (r.anchor >= 0 && r.anchor < ps.length && ps[r.anchor] != null) {
            out.add("Beats found in every strap  ·  " + r.matchedBeats);
            String an = ps[r.anchor].letter;
            for (int k = 0; k < ps.length; k++) {
                if (k == r.anchor || ps[k] == null || r.offsetMs == null || k >= r.offsetMs.length || Double.isNaN(r.offsetMs[k])) continue;
                String sd = r.matchSdMs != null && k < r.matchSdMs.length && !Double.isNaN(r.matchSdMs[k]) ? String.format(Locale.UK, ", beat to beat within %.1f ms", r.matchSdMs[k]) : "";
                out.add(String.format(Locale.UK, "Clock of strap %s against %s  ·  %+.1f ms%s (the straps' clocks differ; this also holds the time between the two leads' peaks)", ps[k].letter, an, r.offsetMs[k], sd));
            }
        }
        if (r.closure) {
            out.add(String.format(Locale.UK, "Closure, I + III against II  ·  %.0f uV left over, %.0f %% of II", r.closureRmsUv, r.closureRelPct));
            String a = letterOf(ps, r.packetLead, "I"), b = letterOf(ps, r.packetLead, "II"), c = letterOf(ps, r.packetLead, "III");
            String g = gainLine(b, a, r.gainII_I); if (!g.isEmpty()) out.add(g);
            g = gainLine(c, a, r.gainIII_I); if (!g.isEmpty()) out.add(g);
        }
        if (r.twin) {
            String a = r.anchor >= 0 && r.anchor < ps.length && ps[r.anchor] != null ? ps[r.anchor].letter : "", b = "";
            for (int k = 0; k < ps.length; k++) if (k != r.anchor && ps[k] != null && r.packetLead != null && k < r.packetLead.length && "I".equals(r.packetLead[k])) b = ps[k].letter;
            if (!Double.isNaN(r.twinCorr)) out.add(String.format(Locale.UK, "Twin  ·  the two beats match %.3f (1 = the same shape)  ·  %.0f uV apart", r.twinCorr, r.twinRmsUv));
            String g = gainLine(b, a, r.twinGain); if (!g.isEmpty()) out.add(g);
        }
        return out;
    }

    /** The scale bar of the panels for a plotted range in uV: the largest of 10, 20, 50 ... 5000 that is at most half the range. */
    static float barUv(float range) { float[] c = { 5000, 2000, 1000, 500, 200, 100, 50, 20, 10 }; for (float v : c) if (v <= range / 2f) return v; return 10; }

    /** The LEAD_JOIN log line. 0.104.0: axis = the shown axis (axisPqDeg, baseline just before the QRS); axis_p_base = axisDeg (baseline on the P wave), kept as a second number. */
    static String joinLog(String key, int packets, SixLead.Result r) {
        return String.format(Locale.US, "LEAD_JOIN ok=%d key=%s packets=%d matched=%d axis=%.1f axis_p_base=%.1f two_strap=%d rI=%.0f rII=%.0f rIII=%.0f closure=%d closure_rel_pct=%.1f gain_II_I=%.3f gain_III_I=%.3f twin=%d problems=%d",
                r.ok ? 1 : 0, key, packets, r.matchedBeats, axisShown(r), r.axisDeg, twoStrap(r) ? 1 : 0, r.rI, r.rII, r.rIII, r.closure ? 1 : 0, r.closureRelPct, r.gainII_I, r.gainIII_I, r.twin ? 1 : 0, r.problems == null ? 0 : r.problems.size());
    }
}
