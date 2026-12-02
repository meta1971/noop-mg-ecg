package com.noop.mgecg;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

// FILE VERSION 0.108.0 (2 Dec 2026): NEW. Strap gains from a closure run (three limb leads measured, r.closure, run L5) and their use on later six-lead results.
// SixLead's total-least-squares gains give each strap's gain against the strap that measured lead I: gainII_I = g(II strap) / g(I strap), gainIII_I = g(III strap) / g(I strap). They are stored as each strap's gain
// AGAINST STRAP A (g(A) = 1), so every strap pair follows (B / C = gB / gC), with the run key, the run's time and the time they were stored (LeadStore.putGains, one line per closure run).
// Stored only when usable: gains finite and within 0.5..2, condition figure above 0.02 (I and III not alike in shape), closure residual at most 50 % of II. On a later six-lead result that is not itself a closure
// result, packet k's amplitudes are divided by its strap's gain against A (divisors) in a second join; the stored packets are never changed. Pure Java (tested off the phone). Research display, not a diagnosis.
final class LeadGains {
    private LeadGains() { }

    static final double LO = 0.5, HI = 2.0, COND_MIN = 0.02, REL_MAX = 50.0;

    /** One closure run's strap gains. gA / gB / gC = each strap's gain against strap A (gA = 1); NaN = the strap was not in the run. */
    static final class Set {
        String key = "", run = "", lI = "", lII = "", lIII = "";
        long runMs, savedMs;
        double gA = Double.NaN, gB = Double.NaN, gC = Double.NaN, relPct = Double.NaN, cond = Double.NaN, gainII_I = Double.NaN, gainIII_I = Double.NaN;
        /** The gain of this strap against strap A, NaN when not measured. */
        double of(String letter) { return "A".equals(letter) ? gA : "B".equals(letter) ? gB : "C".equals(letter) ? gC : Double.NaN; }
    }

    private static boolean finite(double v) { return !Double.isNaN(v) && !Double.isInfinite(v); }
    private static boolean inRange(double v) { return finite(v) && v >= LO && v <= HI; }

    private static String letterOf(LeadPacket[] ps, String[] lead, String want) {
        if (ps == null || lead == null) return "";
        for (int i = 0; i < ps.length && i < lead.length; i++) if (ps[i] != null && want.equals(lead[i])) return ps[i].letter == null ? "" : ps[i].letter;
        return "";
    }

    /** "" when this closure result's gains can be stored; else why not, in plain words. */
    static String why(LeadPacket[] ps, SixLead.Result r) {
        if (r == null || !r.closure) return "not a closure run";
        if (!r.ok) return "the run could not be joined";
        if (r.divided != null) return "already gain-corrected";
        if (!finite(r.gainII_I) || !finite(r.gainIII_I)) return "the gain ratios could not be worked out";
        if (!inRange(r.gainII_I) || !inRange(r.gainIII_I)) return String.format(Locale.UK, "a gain ratio is outside %.1f to %.1f (II/I %.2f, III/I %.2f)", LO, HI, r.gainII_I, r.gainIII_I);
        if (!(r.gainCond > COND_MIN)) return "leads I and III are too alike in shape for the gains to be trusted";
        if (!(r.closureRelPct <= REL_MAX)) return "I + III does not add up to II well enough";
        String a = letterOf(ps, r.packetLead, "I"), b = letterOf(ps, r.packetLead, "II"), c = letterOf(ps, r.packetLead, "III");
        if (a.isEmpty() || b.isEmpty() || c.isEmpty()) return "a strap's lead is not known";
        if (!"A".equals(a) && !"A".equals(b) && !"A".equals(c)) return "strap A was not in the run";
        return "";
    }

    /** The gains of a closure result (r from SixLead.join(ps), not divided), or null (why() says why). */
    static Set from(LeadPacket[] ps, SixLead.Result r, long savedMs) {
        if (!why(ps, r).isEmpty()) return null;
        Set g = new Set();
        g.lI = letterOf(ps, r.packetLead, "I"); g.lII = letterOf(ps, r.packetLead, "II"); g.lIII = letterOf(ps, r.packetLead, "III");
        double[] rel = new double[3]; java.util.Arrays.fill(rel, Double.NaN);      // against the lead-I strap
        rel[idx(g.lI)] = 1.0; rel[idx(g.lII)] = r.gainII_I; rel[idx(g.lIII)] = r.gainIII_I;
        double ga = rel[0];
        g.gA = 1.0; g.gB = rel[1] / ga; g.gC = rel[2] / ga;
        g.relPct = r.closureRelPct; g.cond = r.gainCond; g.gainII_I = r.gainII_I; g.gainIII_I = r.gainIII_I;
        LeadPacket p0 = null; for (LeadPacket p : ps) if (p != null) { p0 = p; break; }
        g.key = p0 == null ? "" : p0.key(); g.run = p0 == null ? "" : p0.run;
        g.runMs = runMs(ps); g.savedMs = savedMs;
        return g;
    }

    private static int idx(String l) { return "A".equals(l) ? 0 : "B".equals(l) ? 1 : 2; }

    /** The run's time: the shared start (triAt) when there is one, else the earliest reading start. */
    static long runMs(LeadPacket[] ps) {
        long at = 0L, min = Long.MAX_VALUE;
        if (ps != null) for (LeadPacket p : ps) if (p != null) { if (p.triAt > 0L) at = p.triAt; min = Math.min(min, p.startMs); }
        return at > 0L ? at : min == Long.MAX_VALUE ? 0L : min;
    }

    /** True when stored gains are shown with a result: a joined six-lead result that is not itself a closure result. */
    static boolean applies(SixLead.Result r) { return r != null && r.ok && !r.closure && r.leads != null && r.leads.containsKey("II"); }

    /** The divisor of each packet (its strap's gain against A; 1 for a packet left out of the join), or null when a strap of the join has no stored gain or one outside 0.5..2. */
    static double[] divisors(Set g, LeadPacket[] ps, SixLead.Result r) {
        if (g == null || ps == null || r == null || r.packetLead == null) return null;
        double[] d = new double[ps.length]; boolean any = false;
        for (int k = 0; k < ps.length; k++) {
            d[k] = 1.0;
            if (ps[k] == null || k >= r.packetLead.length || r.packetLead[k].isEmpty()) continue;
            double v = g.of(ps[k].letter);
            if (!inRange(v)) return null;
            d[k] = v; any = true;
        }
        return any ? d : null;
    }

    private static String when(long ms) { return new SimpleDateFormat("d MMM HH:mm", Locale.UK).format(new Date(ms)); }

    /** "Strap gains measured on 2 Dec 21:50 (closure run L5): B x1.03 of A, C x0.97 of A". */
    static String line(Set g) {
        if (g == null) return "";
        StringBuilder sb = new StringBuilder("Strap gains measured on " + when(g.runMs) + " (closure run" + (g.run.isEmpty() ? "" : " " + g.run) + "): ");
        boolean first = true;
        for (String l : new String[] { "B", "C" }) { double v = g.of(l); if (!finite(v)) continue; sb.append(first ? "" : ", ").append(String.format(Locale.UK, "%s x%.2f of A", l, v)); first = false; }
        return sb.toString();
    }

    /** The divisors in words for the straps of one result: "A x1.00, C x0.97". */
    static String usedLine(LeadPacket[] ps, double[] d) {
        if (ps == null || d == null) return "";
        StringBuilder sb = new StringBuilder();
        for (int k = 0; k < ps.length && k < d.length; k++) if (ps[k] != null) sb.append(sb.length() == 0 ? "" : ", ").append(String.format(Locale.UK, "%s x%.2f", ps[k].letter, d[k]));
        return sb.toString();
    }

    // ------------------------------------------------------------------ one line per closure run in LeadStore's gains file
    static String encode(Set g) {
        return String.format(Locale.US, "1;%s;%s;%d;%d;%.6f;%.6f;%.6f;%.3f;%.6f;%.6f;%.6f;%s;%s;%s",
                clean(g.key), clean(g.run), g.runMs, g.savedMs, g.gA, g.gB, g.gC, g.relPct, g.cond, g.gainII_I, g.gainIII_I, clean(g.lI), clean(g.lII), clean(g.lIII));
    }

    /** null for a line that is not a version-1 gains line or whose numbers are out of range. */
    static Set decode(String line) {
        try {
            if (line == null) return null;
            String[] f = line.trim().split(";", -1);
            if (f.length < 15 || !"1".equals(f[0])) return null;
            Set g = new Set();
            g.key = f[1]; g.run = f[2]; g.runMs = Long.parseLong(f[3]); g.savedMs = Long.parseLong(f[4]);
            g.gA = d(f[5]); g.gB = d(f[6]); g.gC = d(f[7]); g.relPct = d(f[8]); g.cond = d(f[9]); g.gainII_I = d(f[10]); g.gainIII_I = d(f[11]);
            g.lI = f[12]; g.lII = f[13]; g.lIII = f[14];
            if (g.key.isEmpty() || g.runMs <= 0L) return null;
            for (double v : new double[] { g.gA, g.gB, g.gC }) if (!Double.isNaN(v) && !inRange(v)) return null;
            return g;
        } catch (Throwable t) { return null; }
    }

    private static double d(String s) { return "NaN".equals(s) ? Double.NaN : Double.parseDouble(s); }
    private static String clean(String s) { return s == null ? "" : s.replace(";", "").replace("\n", "").replace("\r", ""); }
}
