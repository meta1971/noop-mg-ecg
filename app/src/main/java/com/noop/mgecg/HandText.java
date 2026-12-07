package com.noop.mgecg;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

// FILE VERSION 0.119.0 (6 Dec 2026): NEW. The words of the result cards of the hands-only runs L9 to L12 (HandLeads): the big line, the measured lines (every microvolt line carries ScaleSetting.tag(), passed in),
// the log lines LEAD_GOLDBERGER, LEAD_FLOOR, LEAD_ARMS, LEAD_CHEST, the floor packet's line and the note that every copy needs this version. Pure Java (tested off the phone). Plain words, not a diagnosis.
final class HandText {
    private HandText() { }

    private static boolean nan(double v) { return Double.isNaN(v) || Double.isInfinite(v); }
    private static String uv(double v) { return nan(v) ? "-" : String.format(Locale.UK, "%+.0f uV", v); }
    private static String uv1(double v) { return nan(v) ? "-" : String.format(Locale.UK, "%.1f uV", v); }
    private static String f2(double v) { return nan(v) ? "-" : String.format(Locale.UK, "%.2f", v); }
    private static String f3(double v) { return nan(v) ? "-" : String.format(Locale.UK, "%.3f", v); }

    /** Runs L9 to L12 are new in 0.119.0: a copy on an older version does not know them (it records a plain reading, sends no packet and refuses these packets). */
    static final String NEW_RUN_NOTE = "Runs L9 to L12 need MG Heart 0.119.0 in every copy (A, B and C). A copy on an older version records a plain reading, sends no packet for this run and refuses the packets of these runs; Send again cannot fix that. Update every copy to 0.119.0 and run it again.";

    /** A floor strap's packet line: "Strap B  ·  no lead (the floor)  ·  noise 8-25 Hz 5.0 uV  ·  contact 100 %". */
    static String floorPacketLine(LeadPacket p) {
        double[] b = HandLeads.bands(p);
        return String.format(Locale.UK, "Strap %s  ·  %s  ·  noise 8-25 Hz %s  ·  contact %.0f %%  ·  %s", p.letter, LeadText.leadName(p.role), uv1(nan(b[1]) ? p.noiseUv : b[1]), 100.0 * p.leadOnShare, LeadText.where(p.role));
    }

    // ------------------------------------------------------------------ L9
    static String goldHeadline(HandLeads.Gold g) {
        if (g == null || nan(g.w)) return "";
        return String.format(Locale.UK, "w %.2f (Goldberger 0.50)  ·  fit left over %.1f %%", g.w, g.residQrsPct);
    }
    static List<String> goldLines(HandLeads.Gold g, String tag) {
        List<String> out = new ArrayList<>(); String t = tag == null ? "" : tag;
        if (g == null || nan(g.a)) return out;
        out.add(String.format(Locale.UK, "%s = %s x %s + %s x %s  ·  least squares over the QRS of the aligned averaged beats  ·  left over %.1f %% (QRS), %.1f %% (whole beat)", g.lc, f3(g.b), g.lb, f3(g.a), g.la, g.residQrsPct, g.residBeatPct));
        out.add(String.format(Locale.UK, "Right hand's share of %s's clasp  ·  w %.2f  ·  0.50 is Goldberger's aVF  ·  %s", g.lc, g.w, g.gainsUsed ? "strap gains of run " + g.gainsFrom + " applied (a / b x gain " + g.la + " / gain " + g.lb + ")" : "straps taken as equal (no stored strap gains: run L5 or L7 keeps them)"));
        out.add(String.format(Locale.UK, "Strap %s's gain  ·  against %s %s  ·  against %s %s", g.lc, g.lb, f3(g.gCB), g.la, f3(g.gCA)));
        out.add(String.format(Locale.UK, "aVF measured (%s) R %s  ·  I / 2 + III from %s and %s %s  ·  measured / worked out %s  ·  shape match %s%s", g.lc, uv(g.rC), g.la, g.lb, uv(g.rPred), f2(g.predRatio), f3(g.predCorr), t));
        out.add(String.format(Locale.UK, "R  ·  I %s  ·  III %s%s", uv(g.rI), uv(g.rIII), t));
        out.add(String.format(Locale.UK, "Laid on %s's beat  ·  %s %+.2f ms, %s %+.2f ms (shapes)  ·  beats matched: %s %d, %s %d", g.la, g.lb, g.shB, g.lc, g.shC, g.lb, g.matchedB, g.lc, g.matchedC));
        return out;
    }
    static String goldLog(String key, HandLeads.Gold g) {
        return String.format(Locale.US, "LEAD_GOLDBERGER ok=%d key=%s a=%.4f b=%.4f w=%.4f w_raw=%.4f gains=%s g_c_b=%.4f g_c_a=%.4f resid_qrs_pct=%.2f resid_beat_pct=%.2f r_avf=%.0f r_pred=%.0f ratio=%.3f corr=%.4f sh_b_ms=%.2f sh_c_ms=%.2f matched_b=%d matched_c=%d problems=%d",
                g.ok ? 1 : 0, key, g.a, g.b, g.w, g.wRaw, g.gainsUsed ? g.gainsFrom.replace(' ', '_') : "none", g.gCB, g.gCA, g.residQrsPct, g.residBeatPct, g.rC, g.rPred, g.predRatio, g.predCorr, g.shB, g.shC, g.matchedB, g.matchedC, g.problems.size());
    }

    // ------------------------------------------------------------------ L10
    static String floorHeadline(HandLeads.Floor f) {
        if (f == null || f.bands.isEmpty()) return "";
        StringBuilder sb = new StringBuilder("8-25 Hz noise");
        for (int i = 0; i < f.letters.size(); i++) { double v = f.bands.get(i)[1]; sb.append("  ·  ").append(f.letters.get(i)).append(' ').append(nan(v) ? "-" : String.format(Locale.UK, "%.1f", v)); }
        return sb.append(" uV").toString();
    }
    static List<String> floorLines(HandLeads.Floor f, String tag) {
        List<String> out = new ArrayList<>(); String t = tag == null ? "" : tag;
        if (f == null) return out;
        for (int i = 0; i < f.letters.size(); i++) {
            double[] b = f.bands.get(i); boolean fl = HandLeads.isFloor(f.roles.get(i));
            HandLeads.Avg av = null; for (HandLeads.Avg x : f.avgs) if (x.letter.equals(f.letters.get(i))) av = x;
            if (fl && av != null && !nan(av.midClean)) out.add(String.format(Locale.UK, "Strap %s (floor, leg against leg)  ·  with the ECG left taken out: 0.67-5 Hz %s  ·  8-25 Hz %s  ·  50 Hz %s  ·  as the strap measured it: 0.5-5 Hz %s, 8-25 Hz %s%s", f.letters.get(i), uv1(av.loClean), uv1(av.midClean), uv1(b[2]), uv1(b[0]), uv1(b[1]), t));
            else out.add(String.format(Locale.UK, "Strap %s (%s)  ·  0.5-5 Hz %s  ·  8-25 Hz %s  ·  50 Hz %s  ·  %s%s", f.letters.get(i), fl ? "floor, leg against leg" : "fingertip, lead I", uv1(b[0]), uv1(b[1]), uv1(b[2]), b[3] > 0 ? String.format(Locale.UK, "%.0f blocks of 10 s with contact", b[3]) : "no 10 s block with contact", t));
        }
        for (HandLeads.Avg a : f.avgs) {
            if (a.found) out.add(String.format(Locale.UK, "ECG left on %s  ·  %s peak to peak, %s of %s's R (%s)  ·  %.1f x the averaging floor  ·  %d beats  ·  clock %s against %s %+.0f ms%s", a.letter, uv1(a.pp), nan(a.pct) ? "-" : String.format(Locale.UK, "%.1f %%", a.pct), f.la, uv(f.rA), a.ratio, a.beats, a.letter, f.la, a.lagMs, t));
            else out.add(String.format(Locale.UK, "ECG left on %s  ·  none above the averaging floor (%.1f x): at most %s peak to peak, %s of %s's R  ·  %d beats%s", a.letter, nan(a.ratio) ? 0.0 : a.ratio, uv1(a.pp), nan(a.pct) ? "-" : String.format(Locale.UK, "%.1f %%", a.pct), f.la, a.beats, t));
        }
        if (!nan(f.sumPp)) out.add(String.format(Locale.UK, "B + C  ·  %s peak to peak (%s of %s's R): the two legs' own paths from the pod to the clasp%s", uv1(f.sumPp), nan(f.sumPct) ? "-" : String.format(Locale.UK, "%.1f %%", f.sumPct), f.la, t));
        if (!nan(f.handShare) && !f.bands.isEmpty()) {
            double a = f.bands.get(0)[1];
            out.add(String.format(Locale.UK, "Strap %s's 8-25 Hz noise %s, the floor %s: about %.0f %% of %s's noise power comes from the hand, fingertip and arm, the rest from the strap and the skin under it.", f.la, uv1(a), uv1(f.floorMid), f.handShare, f.la));
        }
        if (!nan(f.handShareLo) && !f.bands.isEmpty()) out.add(String.format(Locale.UK, "Slow part (movement, breathing, contact drift)  ·  strap %s 0.5-5 Hz %s against the floor's 0.67-5 Hz %s: about %.0f %% from the hand.", f.la, uv1(f.bands.get(0)[0]), uv1(f.floorLo), f.handShareLo));
        return out;
    }
    static String floorLog(String key, HandLeads.Floor f) {
        StringBuilder sb = new StringBuilder("LEAD_FLOOR ok=" + (f.ok ? 1 : 0) + " key=" + key);
        for (int i = 0; i < f.letters.size(); i++) { double[] b = f.bands.get(i); sb.append(String.format(Locale.US, " %s_lo=%.2f %s_mid=%.2f %s_hum=%.2f %s_blocks=%.0f", f.letters.get(i), b[0], f.letters.get(i), b[1], f.letters.get(i), b[2], f.letters.get(i), b[3])); }
        for (HandLeads.Avg a : f.avgs) sb.append(String.format(Locale.US, " %s_ecg_pp=%.2f %s_ecg_pct=%.2f %s_ratio=%.2f %s_found=%d %s_lag_ms=%.1f %s_beats=%d %s_lo_clean=%.2f %s_mid_clean=%.2f", a.letter, a.pp, a.letter, a.pct, a.letter, a.ratio, a.letter, a.found ? 1 : 0, a.letter, a.lagMs, a.letter, a.beats, a.letter, a.loClean, a.letter, a.midClean));
        sb.append(String.format(Locale.US, " sum_pp=%.2f r_a=%.0f hand_share_pct=%.1f hand_share_lo_pct=%.1f problems=%d", f.sumPp, f.rA, f.handShare, f.handShareLo, f.problems.size()));
        return sb.toString();
    }

    // ------------------------------------------------------------------ L11
    static List<String> armLines(HandLeads.Arms a, String tag) {
        List<String> out = new ArrayList<>(); String t = tag == null ? "" : tag;
        if (a == null) return out;
        StringBuilder bl = new StringBuilder("This run's 8-25 Hz noise");
        boolean anyB = false; for (int i = 0; i < a.letters.size(); i++) { double v = a.bands.get(i)[1]; if (!nan(v)) anyB = true; bl.append("  ·  ").append(a.letters.get(i)).append(' ').append(uv1(v)); }
        if (anyB) out.add(bl.append(t).toString());
        if (a.l8Key.isEmpty()) { out.add("No L8 (fingertip) run in this copy yet to set the noise against."); return out; }
        StringBuilder sb = new StringBuilder((a.byBand ? "8-25 Hz noise" : "Beat-to-beat noise (the L8 run carries no noise blocks)") + " against your newest L8 run (fingertips, " + HandLeads.when(a.l8Ms) + ")");
        for (int i = 0; i < a.letters.size(); i++) {
            double x = a.byBand ? a.bands.get(i)[1] : a.noise.get(i)[0], y = a.byBand ? a.l8Bands.get(i)[1] : a.noise.get(i)[1];
            sb.append("  ·  ").append(a.letters.get(i)).append(' ').append(nan(x) ? "-" : String.format(Locale.UK, "%.1f", x)).append(" against ").append(nan(y) ? "-" : String.format(Locale.UK, "%.1f", y));
        }
        out.add(sb.append(" uV").append(t).toString());
        if (!nan(a.meanRatio)) {
            double pc = Math.abs(1 - a.meanRatio) * 100;
            out.add(a.meanRatio <= HandLeads.QUIETER ? String.format(Locale.UK, "On average %.0f %% quieter than with fingertips.", pc) : a.meanRatio >= 1.1 ? String.format(Locale.UK, "On average %.0f %% noisier than with fingertips.", pc) : "About as quiet as with fingertips.");
            if (a.quieter) out.add(TIP);
        }
        return out;
    }
    static final String TIP = "Tip: this posture was quieter than fingertips, and nothing has to be held: it suits long readings (a 5-minute HRV reading).";
    static String armLog(String key, HandLeads.Arms a) {
        StringBuilder sb = new StringBuilder("LEAD_ARMS key=" + key + " l8_key=" + (a.l8Key.isEmpty() ? "-" : a.l8Key));
        for (int i = 0; i < a.letters.size(); i++) { double[] n = a.noise.get(i); sb.append(String.format(Locale.US, " %s_noise=%.1f %s_l8_noise=%.1f %s_mid=%.2f %s_l8_mid=%.2f", a.letters.get(i), n[0], a.letters.get(i), n[1], a.letters.get(i), a.bands.get(i)[1], a.letters.get(i), a.l8Bands.get(i)[1])); }
        return sb.append(String.format(Locale.US, " by=%s mean_ratio=%.3f quieter=%d", a.byBand ? "band_8_25" : "beat_noise", a.meanRatio, a.quieter ? 1 : 0)).toString();
    }

    // ------------------------------------------------------------------ L12
    private static String rs(double r, double s) { return nan(r) || nan(s) || s == 0 ? "-" : String.format(Locale.UK, "%.2f", Math.abs(r) / Math.abs(s)); }
    static String chestHeadline(HandLeads.Chest c) {
        if (c == null || !c.ok) return "";
        StringBuilder sb = new StringBuilder();
        if (!c.siteC.isEmpty()) sb.append(c.siteC).append(" R/S ").append(rs(c.rC, c.sC));
        if (!c.siteB.isEmpty()) sb.append(sb.length() == 0 ? "" : "  ·  ").append(c.siteB).append(" R/S ").append(rs(c.rB, c.sB));
        return sb.toString();
    }
    static List<String> chestLines(HandLeads.Chest c, String tag) {
        List<String> out = new ArrayList<>(); String t = tag == null ? "" : tag;
        if (c == null || c.ref == null) return out;
        out.add(String.format(Locale.UK, "Lead III from run %s, %s (its median beat, laid on this run's lead I by the R: shape match %s, size %s)", c.refRun, HandLeads.when(c.refMs), f3(c.corrI), f2(c.gainI)));
        if (!c.siteC.isEmpty()) out.add(String.format(Locale.UK, "%s (Wilson)  ·  R %s  ·  S %s  ·  R/S %s  ·  from %s (%s against the left arm) - (III - I) / 3%s", c.siteC, uv(c.rC), uv(c.sC), rs(c.rC, c.sC), c.lc, c.siteC, t));
        if (!c.siteB.isEmpty()) out.add(String.format(Locale.UK, "%s (Wilson)  ·  R %s  ·  S %s  ·  R/S %s  ·  from %s (%s against the right arm) - (2 I + III) / 3%s", c.siteB, uv(c.rB), uv(c.sB), rs(c.rB, c.sB), c.lb, c.siteB, t));
        out.add("The 12-lead session screen (its NO WIRE part) puts V1 to V6 of the newest L12a, L12b and L12c beside the limb leads.");
        return out;
    }
    static String chestLog(String key, HandLeads.Chest c) {
        return String.format(Locale.US, "LEAD_CHEST ok=%d key=%s ref=%s ref_run=%s corr_i=%.4f gain_i=%.3f shift_i_ms=%.2f %s_r=%.0f %s_s=%.0f %s_r=%.0f %s_s=%.0f problems=%d",
                c.ok ? 1 : 0, key, c.refKey.isEmpty() ? "-" : c.refKey, c.refRun.isEmpty() ? "-" : c.refRun, c.corrI, c.gainI, c.shiftI, c.siteC.isEmpty() ? "vc" : c.siteC, c.rC, c.siteC.isEmpty() ? "vc" : c.siteC, c.sC, c.siteB.isEmpty() ? "vb" : c.siteB, c.rB, c.siteB.isEmpty() ? "vb" : c.siteB, c.sB, c.problems.size());
    }
}
