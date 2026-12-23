package com.noop.mgecg;

// FILE VERSION 0.151.0 (23 Dec 2026): (COMPARE) two or three finished lead runs side by side, the pure part: which stored runs can be compared (the ones the six-lead join is made for), the table (axis as on the
//   card, sizes of I and III, clean beats, heart rate, ankle tilt, how far wrist and ankle turned against the first run) and the one sentence about what repeats give, only for the axis, only for runs of one
//   code, and only where his own band exists (LeadHistory.band, at least BAND_MIN earlier plain runs). Reads what the app stores. Tested off the phone (Runs151Test).

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;

final class LeadCompare {
    private LeadCompare() { }

    static final int MAX = 3;

    static final class Col { String key = "", run = "", when = ""; long atMs; List<LeadPacket> ps = new ArrayList<>(); SixLead.Result r; RunCheck.Rec rec; double axis = Double.NaN, hr = Double.NaN; String tag = ""; }

    /** The run codes the six-lead join is made for. */
    static boolean comparable(String run) { return TriGo.isRun(run) && !TriGo.sameLead(run) && !TriGo.isHandRun(run) && !TriGo.isBridgeRun(run); }

    /** The runs that can be picked, newest first (at least two straps' packets). recs = the run-to-run records (RunCheckLog). The join is not made here. */
    static List<Col> list(List<LeadPacket> all, List<RunCheck.Rec> recs, TimeZone tz) {
        Map<String, Col> by = new LinkedHashMap<>();
        if (all != null) for (LeadPacket p : all) {
            if (p == null || !comparable(p.run)) continue;
            Col c = by.get(p.key());
            if (c == null) { c = new Col(); c.key = p.key(); c.run = p.run; c.atMs = p.triAt > 0L ? p.triAt : p.startMs; c.rec = RunCheck.find(recs, c.key); c.tag = c.rec == null ? "" : c.rec.tag; by.put(c.key, c); }
            if (c.rec != null) RunsToDo.trueLead(p, c.rec.step);
            c.ps.add(p);
        }
        List<Col> out = new ArrayList<>(); java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("d MMM HH:mm", Locale.UK); f.setTimeZone(tz);
        for (Col c : by.values()) {
            if (c.ps.size() < 2) continue;
            java.util.Collections.sort(c.ps, new java.util.Comparator<LeadPacket>() { @Override public int compare(LeadPacket a, LeadPacket b) { return a.letter.compareTo(b.letter); } });
            c.when = f.format(new java.util.Date(c.atMs)); out.add(c);
        }
        java.util.Collections.sort(out, new java.util.Comparator<Col>() { @Override public int compare(Col a, Col b) { return Long.compare(b.atMs, a.atMs); } });
        return out;
    }

    /** Makes the join and the numbers of one column (worker thread). */
    static void fill(Col c) {
        c.r = c.rec != null && RunsToDo.RA3.equals(c.rec.step) ? SixLead.join(c.ps.toArray(new LeadPacket[0])) : LeadHistory.joined(c.ps);      // run 3: its own join, never one cached with the wrong lead
        if (joined(c) && c.r.leads.containsKey("II")) c.axis = LeadText.axisCard(c.r);
        for (LeadPacket p : c.ps) if (Double.isNaN(c.hr) && p.hr > 0) c.hr = p.hr;
    }
    static boolean joined(Col c) { return c.r != null && (c.r.ok || c.r.twin) && c.r.leads != null; }

    static final String NONE = "-";
    private static String size(Col c, String lead) {
        if (!joined(c) || !c.r.leads.containsKey(lead)) return NONE;
        double v = "I".equals(lead) ? c.r.rI : c.r.rIII;
        return Double.isNaN(v) ? NONE : String.format(Locale.UK, "%.2f mV", v / 1000.0).replace("-0.00", "0.00");
    }
    private static String tilt(Col c) {
        if (c.rec == null) return NONE;
        for (String l : new String[] { "C", "B" }) { String s = c.rec.site(l); Double t = c.rec.tilt.get(l); if ((PostureCheck.ANKLE_L.equals(s) || "ANKLE_R".equals(s)) && t != null && !t.isNaN()) return Math.round(t) + "°"; }
        return NONE;
    }

    /** The table: rows of { label, one value per run }. */
    static List<String[]> table(List<Col> cs) {
        List<String[]> t = new ArrayList<>(); int n = cs.size();
        String[] run = new String[n + 1], when = new String[n + 1], ax = new String[n + 1], i1 = new String[n + 1], i3 = new String[n + 1], b = new String[n + 1], hr = new String[n + 1], ti = new String[n + 1], w = new String[n + 1], an = new String[n + 1], h = new String[n + 1];
        run[0] = "Run"; when[0] = "When"; ax[0] = "Axis"; i1[0] = "Size of I"; i3[0] = "Size of III"; b[0] = "Clean beats"; hr[0] = "Heart rate"; ti[0] = "Ankle tilt"; w[0] = "Wrist turned"; an[0] = "Ankle turned"; h[0] = "H10";
        for (int k = 0; k < n; k++) {
            Col c = cs.get(k); int j = k + 1;
            run[j] = c.run + (c.tag.isEmpty() ? "" : ", " + c.tag); when[j] = c.when;
            ax[j] = Double.isNaN(c.axis) ? NONE : (LeadText.twoStrap(c.r) ? "about " : "") + Math.round(c.axis) + "°";
            i1[j] = size(c, "I"); i3[j] = size(c, "III");
            StringBuilder sb = new StringBuilder(); for (LeadPacket p : c.ps) sb.append(sb.length() == 0 ? "" : "\n").append(p.letter).append(' ').append(p.cleanBeats); b[j] = sb.toString();
            hr[j] = Double.isNaN(c.hr) ? NONE : String.valueOf(Math.round(c.hr));
            ti[j] = tilt(c);
            w[j] = k == 0 ? "first" : turned(cs.get(0), c, "A"); an[j] = k == 0 ? "first" : turned(cs.get(0), c, "C");
            h[j] = c.rec == null || c.rec.h10 < 0 ? NONE : c.rec.h10 == 1 ? "yes" : "no";
        }
        for (String[] r : new String[][] { run, when, ax, i1, i3, b, hr, ti, w, an, h }) t.add(r);
        return t;
    }
    private static String turned(Col a, Col b, String l) {
        if (a.rec != null && b.rec != null && "C".equals(l) && !a.rec.site(l).equals(b.rec.site(l)) && !a.rec.site(l).isEmpty() && !b.rec.site(l).isEmpty()) return "other place";
        double d = RunCheck.turn(a.rec, b.rec, l); return Double.isNaN(d) ? NONE : Math.round(d) + "°";
    }

    /** "Axis differences under 23° are within what your L1 repeats give (17 earlier runs)."; "" unless every picked run has the same code and his own band exists. The band is the spread of single runs
     *  (SD); two runs differ by up to 2 x SD x root 2 in 95 of 100 repeats. Runs with a tag (right ankle, breath-hold) are no plain repeats and are left out. */
    static String bandLine(List<Col> cs, List<LeadPacket> all, List<RunCheck.Rec> recs) {
        if (cs.size() < 2) return "";
        String run = cs.get(0).run; long first = Long.MAX_VALUE; int axes = 0;
        for (Col c : cs) { if (!c.run.equals(run)) return ""; first = Math.min(first, c.atMs); if (!Double.isNaN(c.axis)) axes++; }
        if (axes < 2) return "";
        List<LeadPacket> plain = RunCheck.plain(all, recs);
        LeadHistory.Band b = LeadHistory.band(LeadHistory.earlier(plain, run, "", first, LeadHistory.BAND_RUNS, null), run);
        return bandText(b.sd[0], b.n[0], run);
    }
    static String bandText(double sd, int n, String run) {
        if (Double.isNaN(sd) || n < LeadHistory.BAND_MIN) return "";
        return String.format(Locale.UK, "Axis differences under %d° are within what your %s repeats give (%d earlier runs).", Math.max(1L, Math.round(2.0 * Math.sqrt(2.0) * sd)), run, n);
    }

    static final String NOTE = "Sizes are the R of the averaged beats. Tilt and turn come from the motion sensors at seconds 16 to 26, kept from version 0.151.0 on. A wrist turned flat on the table is not seen. Research, not a diagnosis.";
}
