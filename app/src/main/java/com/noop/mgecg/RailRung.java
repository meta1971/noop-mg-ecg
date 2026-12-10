package com.noop.mgecg;

// FILE VERSION 0.127.0 (9 Dec 2026, review fixes L2): the GAIN 120 line says the band also accepts a gain-160 strap whose contact takes 21-29 % of the step
//   (TAKE160_LO / HI); the card no longer offers 'Use this K' on a rung reading (SimLadder.useBlock).
// FILE VERSION 0.127.0 (9 Dec 2026): NEW. The RAIL RUNG reading of a 'B   Cell steps' run with R2 of 400 ohm or more (R2 read in place less the probe OFFSET). Pure Java.
//   With R2 about 436-445 ohm (cell 1550-1640 mV, R1 about 100.3 k) the step is about 110,000 counts at gain 120 (never the rail, even with the +3 % step and a
//   heartbeat on top) and about 146,000 at gain 160 (over the rail 126,976 unless the contact takes 13 % or more). CellStepFit says NO VERDICT on any clipped edge;
//   this reading turns the rail itself into evidence:
//     RULE (written down 9 Dec): applies when R2 - OFFSET >= 400 ohm. h120 = 1000 V / 0.0635783, h160 = 1000 V / 0.0476837 (counts).
//     GAIN 160  when 2 or more schedule edges are clipped AND gain 120 cannot reach the rail: 1.03 h120 + the largest heartbeat excursion < 126,976.
//     GAIN 120  when no edge is clipped, 4 or more schedule edges are clean and their median height lies within h120 +-5 % (105,000-115,000 at h120 109,000).
//     NOT DECISIVE otherwise (one clipped edge; clean heights outside the band, e.g. gain 160 with the contact taking 13 % or more; gain 120 could rail with this V).
//   Evidence beside the K verdict, not a K: nothing is applied. Notes cellstep_rung, cellstep_rung_read, cellstep_rung_h.

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

final class RailRung {
    private RailRung() {}

    static final double R2_MIN = 400.0, BAND = 0.05, RAIL = CellStepFit.RAIL, GS = 1.0 + CellStepFit.GS_D;
    static final int MIN_CLIP = 2, MIN_CLEAN = 4;
    /** m3: a gain-160 strap whose contact takes this share of the step lands inside the GAIN 120 band (h120 +-5 % = (1 - take) x h160): 21.3-28.8 %. */
    static final double TAKE160_LO = 1 - (1 + BAND) * CellStepFit.K160 / CellStepFit.K120, TAKE160_HI = 1 - (1 - BAND) * CellStepFit.K160 / CellStepFit.K120;

    static final class Read { boolean applies; String word = "", line = "", why = ""; int clipped, clean; double r2, v, h120, h160, hMed = Double.NaN, beat; }

    /** r = the cell-step score, r2 = R2 read in place less the OFFSET (ohm), vMv = the step V (mV). */
    static Read read(CellStepFit.Res r, double r2, double vMv) {
        Read o = new Read(); o.r2 = r2; o.v = vMv; o.applies = r2 >= R2_MIN && vMv > 0;
        if (!o.applies || r == null) return o;
        o.h120 = 1000.0 * vMv / CellStepFit.K120; o.h160 = 1000.0 * vMv / CellStepFit.K160;
        double bm = 0; if (r.B != null) for (double x : r.B.T) bm = Math.max(bm, Math.abs(x)); o.beat = bm;
        List<Double> hs = new ArrayList<>();
        for (CellStepFit.Row x : r.rows) { if (x.slot < 0) continue; if ("clipped".equals(x.kind)) o.clipped++; else if (x.clean) { o.clean++; hs.add(Math.abs(x.fit.A)); } }
        if (!hs.isEmpty()) { double[] a = new double[hs.size()]; for (int i = 0; i < a.length; i++) a[i] = hs.get(i); o.hMed = CellStepFit.median(a); }
        boolean can120 = GS * o.h120 + bm >= RAIL;
        if (o.clipped >= MIN_CLIP && !can120) o.word = "GAIN 160";
        else if (o.clipped == 0 && o.clean >= MIN_CLEAN && Math.abs(o.hMed / o.h120 - 1) <= BAND) o.word = "GAIN 120";
        else {
            o.word = "NOT DECISIVE";
            o.why = o.clipped >= MIN_CLIP ? "gain 120 could reach the rail with this V (1.03 x " + c(o.h120) + " + a heartbeat of " + c(bm) + ")"
                : o.clipped == 1 ? "one clipped edge only (2 needed)"
                : o.clean < MIN_CLEAN ? o.clean + " clean edges (4 needed)"
                : "no rail, but the clean edges are " + c(o.hMed) + " counts, outside " + c((1 - BAND) * o.h120) + "-" + c((1 + BAND) * o.h120) + (o.hMed > (1 + BAND) * o.h120 ? " (gain 160 with the contact taking part of the step?)" : " (contact attenuation, or a wrong R2 / CELL?)");
        }
        o.line = String.format(Locale.UK, "RAIL RUNG (R2 %.1f ohm, V %.3f mV): gain 120 would give %s counts (1.03 x that plus the heartbeat %s: %s the rail), gain 160 %s (over the rail %s unless the contact takes %.0f %% or more). Seen: %d of the schedule edges clipped, %d clean%s. Reading: %s%s.",
            r2, vMv, c(o.h120), c(bm), can120 ? "CAN reach" : "under", c(o.h160), c(RAIL), Math.max(0, 100 * (1 - RAIL / o.h160)), o.clipped, o.clean, Double.isNaN(o.hMed) ? "" : ", median height " + c(o.hMed),
            o.word.equals("GAIN 160") ? "the rail is evidence for GAIN 160" : o.word.equals("GAIN 120") ? "no rail and the height gain 120 gives: evidence for GAIN 120" : "NOT DECISIVE", o.why.isEmpty() ? "" : " (" + o.why + ")")
            + (o.word.equals("GAIN 120") ? String.format(Locale.UK, " The GAIN 120 band also accepts a gain-160 strap whose contact takes %.0f-%.0f %% of the step (the cell step and the held-level run tell them apart).", 100 * TAKE160_LO, 100 * TAKE160_HI) : "");
        return o;
    }

    static Map<String, String> notes(Read o) {
        Map<String, String> m = new LinkedHashMap<>(); if (!o.applies) return m;
        m.put("cellstep_rung", String.format(Locale.US, "rail R2 %.1f ohm", o.r2)); m.put("cellstep_rung_read", o.word);
        m.put("cellstep_rung_h", String.format(Locale.US, "h120 %.0f h160 %.0f med %s clipped %d clean %d beat %.0f", o.h120, o.h160, Double.isNaN(o.hMed) ? "nan" : String.format(Locale.US, "%.0f", o.hMed), o.clipped, o.clean, o.beat));
        return m;
    }
    private static String c(double v) { return Double.isNaN(v) ? "n/a" : String.format(Locale.UK, "%,.0f", v); }
}
