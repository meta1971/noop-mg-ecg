package com.noop.mgecg;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

// FILE VERSION 0.150.0 (22 Dec 2026): (X2) the history's axis is the card's (LeadText.axisCard: SixWave's QRS axis). (X3) every earlier run shows its T axis and frontal QRS-T angle (SixWave) beside the axis, and band() / bandLine() give his own spread band: median +- 2 SD of the axis, T axis and angle over his newest earlier runs of the same code (BAND_RUNS 20, at least BAND_MIN 8; agent MULTILEAD option 1: L1 SD 8.1 / 6.5 / 12.3 degrees on 24 runs), and say whether this run lies inside it.
// FILE VERSION 0.108.0 (2 Dec 2026): NEW. The run history and the contact quality of the lead-run result card. Pure Java (tested off the phone). Research display, not a diagnosis.
//  earlier()   the earlier runs of the same run code held in this copy (LeadStore), newest first, up to 10: time, the run's main ratio (|III|/|I| when I and III were measured; |III|/|II| in L2; the twin's size
//              ratio in L3), the same ratio corrected for the stored strap gains when there are some, the axis, and per strap clean beats, contact (lead-on share), noise and R spread. Each earlier run is joined
//              once (SixLead.join, cached by its packets).
//  contact()   one line per strap of the current run: contact, noise and R spread (IQR / |median| of the single-beat R amplitudes, LeadPacket.rAmpUv, version 2) against its usual (median spread of the same strap
//              on the same lead in its earlier runs, at least 2); a flag line when the spread is more than FLAG_X times the usual (and at least FLAG_MIN).
final class LeadHistory {
    private LeadHistory() { }

    static final int MAX_ROWS = 10, MIN_AMPS = 8, USUAL_MIN = 2, USUAL_RUNS = 10;
    static final double FLAG_X = 2.0, FLAG_MIN = 0.05;

    // ------------------------------------------------------------------ R spread
    private static double median(double[] v) { if (v.length == 0) return Double.NaN; double[] c = v.clone(); Arrays.sort(c); int n = c.length; return n % 2 == 1 ? c[n / 2] : (c[n / 2 - 1] + c[n / 2]) / 2.0; }
    private static double quantile(double[] sorted, double q) { double pos = q * (sorted.length - 1); int i = (int) Math.floor(pos); double f = pos - i; return i + 1 < sorted.length ? sorted[i] * (1 - f) + sorted[i + 1] * f : sorted[i]; }

    /** {25th percentile, median, 75th percentile} of the packet's single-beat R amplitudes (uV, as recorded); NaN without at least MIN_AMPS of them (a version-1 packet has none). */
    static double[] ampStats(LeadPacket p) {
        if (p == null || p.rAmpUv == null || p.rAmpUv.length < MIN_AMPS) return new double[] { Double.NaN, Double.NaN, Double.NaN };
        double[] v = new double[p.rAmpUv.length]; for (int i = 0; i < v.length; i++) v[i] = p.rAmpUv[i];
        Arrays.sort(v);
        return new double[] { quantile(v, 0.25), quantile(v, 0.5), quantile(v, 0.75) };
    }

    /** IQR / |median| of the single-beat R amplitudes; NaN when not carried or the median is 0. */
    static double spread(LeadPacket p) {
        double[] s = ampStats(p);
        if (Double.isNaN(s[1]) || s[1] == 0) return Double.NaN;
        return Math.abs(s[2] - s[0]) / Math.abs(s[1]);
    }

    /** The usual spread of the strap of cur on its lead: median over its packets (same letter, same lead) that started before cur, the newest USUAL_RUNS with a spread; NaN with fewer than USUAL_MIN.
     *  n[0] receives how many earlier runs it is made of. */
    static double usual(List<LeadPacket> all, LeadPacket cur, int[] n) {
        if (n != null && n.length > 0) n[0] = 0;
        if (all == null || cur == null) return Double.NaN;
        String lead = SixLead.leadOf(cur.role);
        List<LeadPacket> l = new ArrayList<>(all);
        java.util.Collections.sort(l, new java.util.Comparator<LeadPacket>() { @Override public int compare(LeadPacket a, LeadPacket b) { return Long.compare(b.startMs, a.startMs); } });
        double[] v = new double[USUAL_RUNS]; int m = 0;
        for (LeadPacket p : l) {
            if (m >= USUAL_RUNS) break;
            if (p == null || p == cur || p.startMs >= cur.startMs || !cur.letter.equals(p.letter) || !lead.equals(SixLead.leadOf(p.role))) continue;
            double s = spread(p);
            if (!Double.isNaN(s)) v[m++] = s;
        }
        if (n != null && n.length > 0) n[0] = m;
        return m < USUAL_MIN ? Double.NaN : median(Arrays.copyOf(v, m));
    }

    /** The contact quality of the current run: lines (one per strap) and flags (plain sentences, may be empty). */
    static final class Contact { final List<String> lines = new ArrayList<>(), flags = new ArrayList<>(); }

    static Contact contact(LeadPacket[] ps, List<LeadPacket> all) {
        Contact c = new Contact();
        if (ps == null) return c;
        for (LeadPacket p : ps) {
            if (p == null) continue;
            double sp = spread(p); int[] n = { 0 }; double us = usual(all, p, n);
            String r;
            if (Double.isNaN(sp)) r = "R spread not in this packet (sent by a version before 0.108.0)";
            else if (Double.isNaN(us)) r = String.format(Locale.UK, "R spread %.2f (no usual yet: %d earlier run%s with it on %s)", sp, n[0], n[0] == 1 ? "" : "s", LeadText.leadName(p.role));
            else r = String.format(Locale.UK, "R spread %.2f (usual %.2f, %d runs)", sp, us, n[0]);
            c.lines.add(String.format(Locale.UK, "Strap %s  ·  contact %.0f %%  ·  noise %.0f uV  ·  %s", p.letter, 100.0 * p.leadOnShare, p.noiseUv, r));
            if (flag(sp, us)) c.flags.add("Strap " + p.letter + "'s R varied a lot this run (contact?)");
        }
        return c;
    }

    /** True when a spread is more than FLAG_X times the usual and at least FLAG_MIN. */
    static boolean flag(double spread, double usual) { return !Double.isNaN(spread) && !Double.isNaN(usual) && usual > 0 && spread > FLAG_X * usual && spread >= FLAG_MIN; }

    // ------------------------------------------------------------------ the main ratio of a run
    private static int packetOf(SixLead.Result r, String lead) {
        if (r == null || r.packetLead == null) return -1;
        for (int k = 0; k < r.packetLead.length; k++) if (lead.equals(r.packetLead[k])) return k;
        return -1;
    }

    /** {numerator packet, denominator packet} of the run's main ratio and its name in name[0]: |III| / |I| when I and III were measured, else |III| / |II|, else |II| / |I|; the twin's size ratio (second strap / anchor).
     *  null when there is none. */
    static int[] ratioPackets(SixLead.Result r, String[] name) {
        if (r == null || !r.ok && !r.twin) return null;
        if (r.twin && (r.leads == null || !r.leads.containsKey("II"))) {
            int b = -1; for (int k = 0; r.packetLead != null && k < r.packetLead.length; k++) if (k != r.anchor && "I".equals(r.packetLead[k])) b = k;
            if (b < 0 || r.anchor < 0) return null;
            if (name != null) name[0] = "twin size ratio";
            return new int[] { b, r.anchor };
        }
        int i = packetOf(r, "I"), ii = packetOf(r, "II"), iii = packetOf(r, "III");
        if (i >= 0 && iii >= 0) { if (name != null) name[0] = "|III|/|I|"; return new int[] { iii, i }; }
        if (ii >= 0 && iii >= 0) { if (name != null) name[0] = "|III|/|II|"; return new int[] { iii, ii }; }
        if (i >= 0 && ii >= 0) { if (name != null) name[0] = "|II|/|I|"; return new int[] { ii, i }; }
        return null;
    }

    /** The main ratio's value (NaN when there is none). */
    static double ratio(SixLead.Result r) {
        int[] k = ratioPackets(r, null);
        if (k == null) return Double.NaN;
        if (r.twin && (r.leads == null || !r.leads.containsKey("II"))) return r.twinGain;
        String num = r.packetLead[k[0]], den = r.packetLead[k[1]];
        double a = rOf(r, num), b = rOf(r, den);
        return b == 0 || Double.isNaN(a) || Double.isNaN(b) ? Double.NaN : Math.abs(a) / Math.abs(b);
    }

    private static double rOf(SixLead.Result r, String lead) { return "I".equals(lead) ? r.rI : "II".equals(lead) ? r.rII : "III".equals(lead) ? r.rIII : Double.NaN; }

    /** The main ratio with each strap's amplitudes divided by its gain against A (d from LeadGains.divisors): ratio x d(denominator) / d(numerator). NaN without divisors. Measured leads only, so it is exact. */
    static double ratioCorrected(SixLead.Result r, double[] d) {
        int[] k = ratioPackets(r, null);
        double v = ratio(r);
        if (k == null || d == null || k[0] >= d.length || k[1] >= d.length || Double.isNaN(v)) return Double.NaN;
        return v * d[k[1]] / d[k[0]];
    }

    /** "|III|/|I| 0.66", "" when there is no ratio. */
    static String ratioText(SixLead.Result r) {
        String[] nm = { "" }; int[] k = ratioPackets(r, nm); double v = ratio(r);
        return k == null || Double.isNaN(v) ? "" : String.format(Locale.UK, "%s %.2f", nm[0], v);
    }

    // ------------------------------------------------------------------ earlier runs
    /** One earlier run. */
    static final class Row {
        String key = "", run = ""; long atMs; List<LeadPacket> ps = new ArrayList<>(); SixLead.Result r;
        String ratioName = ""; double ratio = Double.NaN, ratioCorr = Double.NaN, axis = Double.NaN; boolean approx;
        double tAxis = Double.NaN, angle = Double.NaN;      // 0.150.0 X3: the run's T axis and frontal QRS-T angle (SixWave; NaN = not measured)
    }

    private static final Map<String, SixLead.Result> CACHE = new LinkedHashMap<String, SixLead.Result>(32, 0.75f, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<String, SixLead.Result> e) { return size() > 40; }
    };

    private static String sig(List<LeadPacket> ps) {
        StringBuilder sb = new StringBuilder();
        for (LeadPacket p : ps) sb.append(p.key()).append('/').append(p.letter).append('/').append(p.startMs).append('/').append(p.cleanBeats).append('/').append(p.strapStart).append('/').append(p.winN).append(';');
        return sb.toString();
    }

    /** SixLead.join of one run's packets, cached by the packets (a late packet changes the signature). */
    static SixLead.Result joined(List<LeadPacket> ps) {
        if (ps == null || ps.size() < 2) return null;
        String s = sig(ps);
        synchronized (CACHE) { SixLead.Result r = CACHE.get(s); if (r != null) return r; }
        SixLead.Result r = SixLead.join(ps.toArray(new LeadPacket[0]));
        synchronized (CACHE) { CACHE.put(s, r); }
        return r;
    }

    /** The earlier runs of run code `run` among all packets (any order), started before curMs and not the run curKey, newest first, at most max. g = stored strap gains (null = none). */
    static List<Row> earlier(List<LeadPacket> all, String run, String curKey, long curMs, int max, LeadGains.Set g) {
        List<Row> out = new ArrayList<>();
        if (all == null || run == null || run.isEmpty()) return out;
        Map<String, List<LeadPacket>> by = new LinkedHashMap<>();
        for (LeadPacket p : all) {
            if (p == null || !run.equals(p.run) || p.key().equals(curKey)) continue;
            List<LeadPacket> l = by.get(p.key()); if (l == null) { l = new ArrayList<>(); by.put(p.key(), l); } l.add(p);
        }
        for (Map.Entry<String, List<LeadPacket>> e : by.entrySet()) {
            List<LeadPacket> l = e.getValue();
            java.util.Collections.sort(l, new java.util.Comparator<LeadPacket>() { @Override public int compare(LeadPacket a, LeadPacket b) { return a.letter.compareTo(b.letter); } });
            Row w = new Row(); w.key = e.getKey(); w.run = run; w.ps = l; w.atMs = LeadGains.runMs(l.toArray(new LeadPacket[0]));
            if (curMs > 0L && w.atMs >= curMs) continue;
            out.add(w);
        }
        java.util.Collections.sort(out, new java.util.Comparator<Row>() { @Override public int compare(Row a, Row b) { return Long.compare(b.atMs, a.atMs); } });
        while (out.size() > max) out.remove(out.size() - 1);
        for (Row w : out) {
            w.r = joined(w.ps);
            if (w.r == null) continue;
            String[] nm = { "" };
            if (ratioPackets(w.r, nm) != null) { w.ratioName = nm[0]; w.ratio = ratio(w.r); }
            // was: w.axis = w.r.leads != null && w.r.leads.containsKey("II") ? LeadText.axisShown(w.r) : Double.NaN;      // 0.150.0 X2 (was)
            w.axis = w.r.leads != null && w.r.leads.containsKey("II") ? LeadText.axisCard(w.r) : Double.NaN;      // 0.150.0 X2: the card's axis (SixWave's)
            if (w.r.waves != null && w.r.leads != null && w.r.leads.containsKey("II")) { w.tAxis = w.r.waves.tAxisDeg; w.angle = w.r.waves.angleDeg; }      // 0.150.0 X3
            w.approx = LeadText.twoStrap(w.r);
            if (g != null && LeadGains.applies(w.r)) w.ratioCorr = ratioCorrected(w.r, LeadGains.divisors(g, w.ps.toArray(new LeadPacket[0]), w.r));
        }
        return out;
    }

    /** "Tue 2 Dec 21:45  ·  |III|/|I| 0.66 (gain-corrected 0.68)  ·  axis about -10°  ·  both 104". */
    static String rowHead(Row w) {
        StringBuilder sb = new StringBuilder(new SimpleDateFormat("EEE d MMM HH:mm", Locale.UK).format(new Date(w.atMs)));
        if (w.r == null) sb.append("  ·  only strap ").append(w.ps.isEmpty() ? "?" : w.ps.get(0).letter).append("'s packet");
        else {
            if (!Double.isNaN(w.ratio)) sb.append(String.format(Locale.UK, "  ·  %s %.2f", w.ratioName, w.ratio)).append(Double.isNaN(w.ratioCorr) ? "" : String.format(Locale.UK, " (gain-corrected %.2f)", w.ratioCorr));
            if (!Double.isNaN(w.axis)) sb.append(String.format(Locale.UK, w.approx ? "  ·  axis about %d°" : "  ·  axis %d°", Math.round(w.axis)));
            if (!Double.isNaN(w.tAxis)) sb.append(String.format(Locale.UK, "  ·  T axis %d°", Math.round(w.tAxis))); if (!Double.isNaN(w.angle)) sb.append(String.format(Locale.UK, "  ·  QRS-T %d°", Math.round(w.angle)));      // 0.150.0 X3
            if (w.r.beatCheck) sb.append("  ·  ").append(w.r.seenAll).append(" beats in every strap");
            if (!w.r.ok && !w.r.twin) sb.append("  ·  not joined");
        }
        return sb.toString();
    }

    // 0.150.0 X3 begin
    /** His own spread band: the newest earlier runs of the same code it is made of, and the fewest it needs (agent MULTILEAD option 1). */
    static final int BAND_RUNS = 20, BAND_MIN = 8;
    static final String[] BAND_NAME = { "axis", "T axis", "QRS-T angle" };

    /** Per measure (0 QRS axis as the card shows it, 1 T axis, 2 frontal QRS-T angle): how many earlier runs have it, their median and SD (n - 1); NaN with fewer than BAND_MIN.
     *  Plain (not circular) statistics: frontal axes of a sitting adult stay far from the +-180 degree seam. */
    static final class Band {
        String run = ""; final int[] n = new int[3];
        final double[] med = { Double.NaN, Double.NaN, Double.NaN }, sd = { Double.NaN, Double.NaN, Double.NaN };
        double lo(int m) { return med[m] - 2 * sd[m]; }
        double hi(int m) { return med[m] + 2 * sd[m]; }
    }

    static double of(Row w, int m) { return w == null || w.r == null ? Double.NaN : m == 0 ? w.axis : m == 1 ? w.tAxis : w.angle; }

    /** The band of the earlier runs (LeadHistory.earlier of the same run code, newest first; at most BAND_RUNS are used). */
    static Band band(List<Row> rows, String run) {
        Band b = new Band(); b.run = run == null ? "" : run;
        for (int m = 0; m < 3; m++) {
            double[] v = new double[BAND_RUNS]; int k = 0;
            if (rows != null) for (Row w : rows) { if (k >= BAND_RUNS) break; double x = of(w, m); if (!Double.isNaN(x) && !Double.isInfinite(x)) v[k++] = x; }
            b.n[m] = k;
            if (k < BAND_MIN) continue;
            double[] a = Arrays.copyOf(v, k); double s = 0, ss = 0; for (double x : a) s += x; double mean = s / k; for (double x : a) ss += (x - mean) * (x - mean);
            b.med[m] = median(a); b.sd[m] = Math.sqrt(ss / (k - 1));
        }
        return b;
    }

    /** The current run's value of measure m (the card's axis, SixWave's T axis and angle); NaN when not measured. */
    static double now(SixLead.Result r, int m) {
        if (r == null || r.leads == null || !r.leads.containsKey("II")) return Double.NaN;
        if (m == 0) return LeadText.axisCard(r);
        return r.waves == null ? Double.NaN : m == 1 ? r.waves.tAxisDeg : r.waves.angleDeg;
    }

    /** "Your usual on L1 (your 20 newest earlier runs; band = middle value +- 2 SD of your own runs): axis 5° (-11 to 21°), T axis 44° (31 to 57°), QRS-T angle 40° (15 to 65°).  ·  This run: axis 3°, T axis 46°,
     *  QRS-T angle 43°: inside your band."; with fewer than BAND_MIN earlier runs how many it still needs; "" without any earlier run. */
    static String bandLine(Band b, SixLead.Result cur) {
        if (b == null || b.n[0] == 0) return "";
        if (b.n[0] < BAND_MIN) return String.format(Locale.UK, "Your own spread band (axis, T axis, QRS-T angle) needs %d earlier %s runs with these numbers; %d so far.", BAND_MIN, b.run, b.n[0]);
        StringBuilder sb = new StringBuilder(String.format(Locale.UK, "Your usual on %s (your %d newest earlier runs; band = middle value ± 2 SD of your own runs):", b.run, b.n[0]));
        String sep = " ";
        for (int m = 0; m < 3; m++) {
            if (Double.isNaN(b.med[m])) continue;
            sb.append(sep).append(String.format(Locale.UK, "%s %d° (%d to %d°%s)", BAND_NAME[m], Math.round(b.med[m]), Math.round(b.lo(m)), Math.round(b.hi(m)), b.n[m] == b.n[0] ? "" : ", " + b.n[m] + " runs")); sep = ", ";
        }
        sb.append(".");
        StringBuilder th = new StringBuilder(), out = new StringBuilder(); int shown = 0;
        for (int m = 0; m < 3; m++) {
            double x = now(cur, m); if (Double.isNaN(x)) continue;
            th.append(shown++ == 0 ? "" : ", ").append(String.format(Locale.UK, "%s %d°", BAND_NAME[m], Math.round(x)));
            if (!Double.isNaN(b.med[m]) && (x < b.lo(m) || x > b.hi(m))) out.append(out.length() == 0 ? "" : ", ").append(BAND_NAME[m]);
        }
        if (shown > 0) sb.append("  ·  This run: ").append(th).append(out.length() == 0 ? ": inside your band." : ": outside your band for " + out + " (a bigger change than your usual run-to-run spread).");
        return sb.toString();
    }
    // 0.150.0 X3 end
    /** "A 117 beats, contact 100 %, noise 16 uV, R spread 0.06  ·  C 112 beats, ...". */
    static String rowStraps(Row w) {
        StringBuilder sb = new StringBuilder();
        for (LeadPacket p : w.ps) {
            double sp = spread(p);
            sb.append(sb.length() == 0 ? "" : "  ·  ").append(String.format(Locale.UK, "%s %d beats, contact %.0f %%, noise %.0f uV", p.letter, p.cleanBeats, 100.0 * p.leadOnShare, p.noiseUv))
              .append(Double.isNaN(sp) ? "" : String.format(Locale.UK, ", R spread %.2f", sp));
        }
        return sb.toString();
    }
}
