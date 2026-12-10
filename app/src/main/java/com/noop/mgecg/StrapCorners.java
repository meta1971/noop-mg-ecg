package com.noop.mgecg;

// FILE VERSION 0.127.0 (9 Dec 2026, review fixes L2): a rail rung reading (note cellstep_rung) is listed as a rail rung, no longer as a cell step (its edges may clip).
// FILE VERSION 0.127.0 (9 Dec 2026): NEW. The STRAP CORNERS card of the Scale lab: this copy's strap (each copy A / B / C has its own strap and its own reading notes).
//   Pure Java. From reading_notes.csv (ReadingNotes.all): the start-up time constants startup_tau_s that CrossChecks wrote (a number only for an accepted, unsaturated
//   start-up; "none" when it saturated or did not fit), their median, quartiles (numpy linear) and n; every cell step's cellstep_ts and every ladder's ladder_ts_ref.
//   Corner (Hz) = 1 / (2 pi ts). Honest when n is small: under 5 start-ups the median is printed but called too few to lean on; none at all says why it can be.

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

final class StrapCorners {
    private StrapCorners() {}

    static final int FEW = 5;
    static double corner(double ts) { return ts > 0 ? 1.0 / (2 * Math.PI * ts) : Double.NaN; }
    static double quant(double[] s, double q) { int n = s.length; if (n == 0) return Double.NaN; double p = (n - 1) * q; int i = (int) Math.floor(p); return i >= n - 1 ? s[n - 1] : s[i] + (p - i) * (s[i + 1] - s[i]); }
    private static double num(String v) { try { double d = Double.parseDouble(v.trim()); return d > 0.05 && d < 5 ? d : Double.NaN; } catch (Throwable e) { return Double.NaN; } }

    static final class Out { int n, none; double med = Double.NaN, q1 = Double.NaN, q3 = Double.NaN; final TreeMap<Long, Double> cell = new TreeMap<>(), ladder = new TreeMap<>(), rung = new TreeMap<>(); final List<String> lines = new ArrayList<>(); }

    /** all = reading start (unix s) -> notes; copy = "A", "B" or "C". stamp formats a reading start for the card (null: the unix seconds). */
    static Out compute(Map<Long, Map<String, String>> all, String copy, java.util.function.LongFunction<String> stamp) {
        Out o = new Out(); List<Double> su = new ArrayList<>();
        if (all != null) for (Map.Entry<Long, Map<String, String>> e : all.entrySet()) {
            Map<String, String> m = e.getValue(); String s = m.get("startup_tau_s");
            if (s != null) { double v = num(s); if (!Double.isNaN(v)) su.add(v); else o.none++; }
            String c = m.get("cellstep_ts"); if (c != null && !Double.isNaN(num(c))) (m.containsKey("cellstep_rung") ? o.rung : o.cell).put(e.getKey(), num(c));
            String l = m.get("ladder_ts_ref"); if (l != null && !Double.isNaN(num(l))) o.ladder.put(e.getKey(), num(l));
        }
        double[] a = new double[su.size()]; for (int i = 0; i < a.length; i++) a[i] = su.get(i); Arrays.sort(a); o.n = a.length;
        if (o.n > 0) { o.med = quant(a, 0.5); o.q1 = quant(a, 0.25); o.q3 = quant(a, 0.75); }
        String who = "STRAP " + copy + " (this copy)";
        if (o.n == 0) o.lines.add(who + ": no start-up time constant in the notes" + (o.none > 0 ? " (" + o.none + " start-ups saturated or did not fit, so none is used)" : " yet") + ". A cell step or a ladder gives ts for this strap.");
        else o.lines.add(String.format(Locale.UK, "%s: start-ups ts %.3f s (median of %d, quartiles %.3f-%.3f s) = corner %.3f Hz%s.%s", who, o.med, o.n, o.q1, o.q3, corner(o.med), o.none > 0 ? "; " + o.none + " saturated or unfitted start-ups left out" : "",
            o.n < FEW ? " Only " + o.n + ": too few to lean on." : ""));
        if (o.cell.isEmpty()) o.lines.add("Cell steps: none held for this strap.");
        else { StringBuilder b = new StringBuilder("Cell steps (ts of the clean edges, median per run):"); for (Map.Entry<Long, Double> e : o.cell.entrySet()) b.append("\n").append(stamp == null ? String.valueOf(e.getKey()) : stamp.apply(e.getKey())).append("  ").append(String.format(Locale.UK, "%.4f s = %.3f Hz", e.getValue(), corner(e.getValue()))); o.lines.add(b.toString()); }
        if (!o.rung.isEmpty()) { StringBuilder b = new StringBuilder("Rail rungs (evidence for the gain; their ts is not a cell step's):"); for (Map.Entry<Long, Double> e : o.rung.entrySet()) b.append("\n").append(stamp == null ? String.valueOf(e.getKey()) : stamp.apply(e.getKey())).append("  ").append(String.format(Locale.UK, "%.4f s", e.getValue())); o.lines.add(b.toString()); }
        if (!o.ladder.isEmpty()) { StringBuilder b = new StringBuilder("Ladders (ts of the edges under 50k counts):"); for (Map.Entry<Long, Double> e : o.ladder.entrySet()) b.append("\n").append(stamp == null ? String.valueOf(e.getKey()) : stamp.apply(e.getKey())).append("  ").append(String.format(Locale.UK, "%.4f s = %.3f Hz", e.getValue(), corner(e.getValue()))); o.lines.add(b.toString()); }
        o.lines.add("Corner = 1 / (2 pi ts). Start-ups include the electrode as well as the strap; the cell step (a DC cell, no phone) measures the strap's pole to about 1 % per run. Each copy shows only its own strap; nothing is applied to the app.");
        return o;
    }
}
