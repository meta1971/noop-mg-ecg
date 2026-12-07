package com.noop.mgecg;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;

// FILE VERSION 0.119.0 (6 Dec 2026): NEW. The result cards of the hands-only runs L9 to L12, from the packets the copies send each other (LeadPacket: median beat, beat times, version-2 beat windows, 0.119.0 noise blocks
// and floor trace). A strap reads (skin under its pod) minus (what conducts on its clasp); a clasp touched by skin of two limbs at once sits at their admittance-weighted average; a limb carries its shoulder's (hip's)
// potential. Pure Java 8, no Android classes (tested off the phone on a synthetic dipole heart). Research display, not a diagnosis.
//  goldberger()  L9: A = I, B = III, C = III + w I (w = the RIGHT fingertip's share of C's clasp). The averaged beats of B and C are laid on A's by the two shifts (-40..+40 ms, then 0.25 ms) that make the least-squares
//                fit C = a A + b B over the QRS (-60..+60 ms) smallest; w = (a / b) x (gain A / gain B) with the newest stored closure gains (LeadGains), else a / b (straps taken as equal); C's gain against B = b,
//                against A = b x gain B / gain A; residual over the QRS and over the beat (-250..+450 ms); aVF measured (C) against I / 2 + III (A / 2 + B as recorded): R and shape.
//  floor()       L10: per strap the median over 10 s blocks with contact (lead-on 90 % or more) of the 0.5-5, 8-25 and 48-52 Hz residual noise; for each floor strap (no lead: B, C) its trace averaged on strap A's beat
//                times: the clock between the straps is not known (strap clocks differ by up to a few hundred ms), so the lag (-0.6..+0.6 s) with the most 8-25 Hz energy in -60..+60 ms is taken; ECG found when that
//                energy is DETECT_X times the median over all lags (the averaging floor), else its size is an upper bound. B + C = the two averages added (each at its own lag). The hand's share of A's noise = 1 - floor^2 / A^2.
//  arms()        L11: the gain match is SixLead.sameLead (as L8); the 8-25 Hz noise of each strap (noise blocks; the beat-to-beat noise LeadPacket.noiseUv when the L8 packets carry no blocks, an L8 run made before
//                0.119.0) against the same strap in the newest L8 (fingertip) run this copy holds.
//  chest()       L12: A = I, B = Vb - RA, C = Vc - LA. Lead III from the newest L1 / L7 / L9 run of the same day (SixLead.join of its limb packets, L9 without C): this run's lead I is laid on that run's lead I by
//                correlation (the R), B and C on A by the QRS energy centre (the L6 assumption); Wilson Vb = B - (2 I + III) / 3, Vc = C - (III - I) / 3, on the earlier run's time base.
//  twelve()      the no-wire 12 leads for TwelveLeadActivity: the limb leads of the newest limb run and V1 .. V6 from the newest L12a / L12b / L12c of the same day.
final class HandLeads {
    private HandLeads() { }

    static final int FS = 500, MIN_BEATS = SixLead.MIN_BEATS;
    static final double MAX_SHIFT_MS = 40.0, DETECT_X = 3.0, LAG_S = 0.6, CONTACT_MIN = 0.9;

    // ------------------------------------------------------------------ roles
    /** The lead a role records for these cards: "I", "-I", "III", "II", "aVF", "floor", "V-RA" (chest against the right arm), "V-LA" (against the left arm), or "". */
    static String kind(String role) {
        if (role == null) return "";
        int k = role.indexOf(':'); String h = (k < 0 ? role : role.substring(0, k)).trim();
        if (h.equals("aVF")) return "aVF";
        if (h.equals("floor")) return "floor";
        if (h.matches("V[1-6] minus RA")) return "V-RA";
        if (h.matches("V[1-6] minus LA")) return "V-LA";
        return SixLead.leadOf(role);
    }
    /** The chest site of an L12 role ("V4 minus RA: ..." -> "V4"); "" otherwise. */
    static String siteOf(String role) { String k = kind(role); return k.startsWith("V-") ? role.trim().substring(0, 2) : ""; }
    static boolean isFloor(String role) { return "floor".equals(kind(role)); }

    /** The packets of a run without the floor packets (the contact-quality lines need beats). Returns the same array when there is none. */
    static LeadPacket[] nonFloor(LeadPacket[] ps) {
        if (ps == null) return null;
        int n = 0; for (LeadPacket p : ps) if (p != null && !isFloor(p.role)) n++;
        if (n == ps.length) return ps;
        LeadPacket[] out = new LeadPacket[n]; int i = 0; for (LeadPacket p : ps) if (p != null && !isFloor(p.role)) out[i++] = p;
        return out;
    }

    private static LeadPacket find(LeadPacket[] ps, String kind) { if (ps != null) for (LeadPacket p : ps) if (p != null && kind.equals(kind(p.role))) return p; return null; }

    // ------------------------------------------------------------------ small helpers
    static double median(double[] v) { if (v.length == 0) return Double.NaN; double[] c = v.clone(); Arrays.sort(c); int n = c.length; return n % 2 == 1 ? c[n / 2] : (c[n / 2 - 1] + c[n / 2]) / 2.0; }
    private static double[] sorted(double[] v) { double[] c = v == null ? new double[0] : v.clone(); Arrays.sort(c); return c; }
    /** The packet's median beat times sign, baseline (median of -150..-100 ms) removed; null when it is not usable. */
    static double[] beat(LeadPacket p, double sign) {
        if (p == null || p.avgUv == null || p.fs != FS || p.pre < 100 || p.avgUv.length < p.pre + 150) return null;
        double[] t = new double[p.avgUv.length];
        for (int i = 0; i < t.length; i++) { t[i] = sign * p.avgUv[i]; if (Double.isNaN(t[i]) || Double.isInfinite(t[i])) return null; }
        double b = median(Arrays.copyOfRange(t, Math.max(0, p.pre - 75), Math.max(1, p.pre - 49)));
        for (int i = 0; i < t.length; i++) t[i] -= b;
        return t;
    }
    private static double at(double[] x, double p) { if (p <= 0) return x[0]; if (p >= x.length - 1) return x[x.length - 1]; int q = (int) Math.floor(p); double f = p - q; return x[q] * (1 - f) + x[q + 1] * f; }
    /** The largest |deflection| within -60..+60 ms of pre, signed. */
    static double peak(double[] x, int pre) { double m = 0; for (int i = Math.max(0, pre - 30); i <= Math.min(x.length - 1, pre + 30); i++) if (Math.abs(x[i]) > Math.abs(m)) m = x[i]; return m; }
    static double maxIn(double[] x, int pre) { double m = Double.NEGATIVE_INFINITY; for (int i = Math.max(0, pre - 30); i <= Math.min(x.length - 1, pre + 30); i++) m = Math.max(m, x[i]); return m; }
    static double minIn(double[] x, int pre) { double m = Double.POSITIVE_INFINITY; for (int i = Math.max(0, pre - 30); i <= Math.min(x.length - 1, pre + 30); i++) m = Math.min(m, x[i]); return m; }
    private static double corr(double[] a, double[] b, int lo, int hi) {
        double ab = 0, aa = 0, bb = 0; for (int i = Math.max(0, lo); i < Math.min(Math.min(a.length, b.length), hi); i++) { ab += a[i] * b[i]; aa += a[i] * a[i]; bb += b[i] * b[i]; }
        return aa > 0 && bb > 0 ? ab / Math.sqrt(aa * bb) : Double.NaN;
    }
    private static float[] toFloat(double[] x) { float[] y = new float[x.length]; for (int i = 0; i < y.length; i++) y[i] = (float) x[i]; return y; }
    private static double centroidMs(double[] x, int pre) { double sw = 0, st = 0; for (int i = Math.max(0, pre - 30); i <= Math.min(x.length - 1, pre + 30); i++) { double w = Math.abs(x[i]); sw += w; st += w * (i - pre); } return sw > 0 ? st / sw * 1000.0 / FS : 0; }
    /** The L6 assumption: the shift (ms) that puts x's QRS energy centre on the anchor's. */
    static double energyShift(double[] anchor, int preA, double[] x, int preX) { double d = centroidMs(anchor, preA) - centroidMs(x, preX); return Math.max(-MAX_SHIFT_MS, Math.min(MAX_SHIFT_MS, d)); }
    /** The shift (ms) of x with the largest correlation (signed) to the anchor over -60..+60 ms: 1 ms grid over +-MAX_SHIFT_MS, then 0.1 ms over +-1 ms. */
    static double bestShift(double[] anchor, int preA, double[] x, int preX) {
        int q0 = Math.max(0, preA - 30), q1 = Math.min(anchor.length - 1, preA + 30); double best = 0, bc = Double.NEGATIVE_INFINITY;
        for (int pass = 0; pass < 2; pass++) {
            double c0 = best, span = pass == 0 ? MAX_SHIFT_MS : 1.0, step = pass == 0 ? 1.0 : 0.1;
            for (double d = c0 - span; d <= c0 + span + 1e-9; d += step) {
                double ds = d * FS / 1000.0, ab = 0, bb = 0;
                for (int i = q0; i <= q1; i++) { double y = at(x, (i - preA) - ds + preX); ab += anchor[i] * y; bb += y * y; }
                double c = bb > 0 ? ab / Math.sqrt(bb) : Double.NEGATIVE_INFINITY;
                if (c > bc) { bc = c; best = d; }
            }
        }
        return Math.max(-MAX_SHIFT_MS, Math.min(MAX_SHIFT_MS, best));
    }
    /** {matched beats, offset ms} of packet p against the anchor a (SixLead.matchClocks). */
    static double[] clocks(LeadPacket a, LeadPacket p) {
        if (a == null || p == null || a.beatS == null || p.beatS == null || a.beatS.length == 0 || p.beatS.length == 0) return new double[] { 0, Double.NaN, Double.NaN };
        return SixLead.matchClocks(sorted(a.beatS), a.strapStart, sorted(p.beatS), p.strapStart);
    }
    private static void signCheck(List<String> pr, LeadPacket p) {
        int exp = SixLead.expectedSignForRole(p.role);
        if (exp != 0 && p.rSign != 0 && p.rSign != exp) pr.add("Copy " + p.letter + " (" + SixLead.leadOf(p.role) + ") shows its R " + (p.rSign > 0 ? "upward" : "downward") + " where " + (exp > 0 ? "upward" : "downward") + " is expected for this lead: check which strap is where and which hand touches the clasp.");
    }
    private static String usable(LeadPacket p) {
        if (p == null) return "missing";
        if (p.fs != FS) return "sampled at " + p.fs + " Hz";
        if (beat(p, 1) == null) return "no usable median beat";
        int n = p.beatS == null ? 0 : p.beatS.length;
        if (n < MIN_BEATS) return "only " + n + " clean beats (" + MIN_BEATS + " are needed)";
        return "";
    }
    private static void shareCheck(List<String> pr, LeadPacket a, LeadPacket p, double[] m) {
        int smaller = Math.min(a.beatS.length, p.beatS.length);
        if (m[0] < 0.6 * smaller) pr.add("Copy " + p.letter + " and copy " + a.letter + " share only " + (int) m[0] + " of " + smaller + " beats: the readings may not be of the same minute, treat the result with care.");
    }

    // ------------------------------------------------------------------ L9: Goldberger aVF
    static final class Gold {
        boolean ok; final List<String> problems = new ArrayList<>(); String la = "", lb = "", lc = "";
        double a = Double.NaN, b = Double.NaN, w = Double.NaN, wRaw = Double.NaN, gCB = Double.NaN, gCA = Double.NaN, residQrsPct = Double.NaN, residBeatPct = Double.NaN;
        double rC = Double.NaN, rPred = Double.NaN, predRatio = Double.NaN, predCorr = Double.NaN, shB = Double.NaN, shC = Double.NaN, rI = Double.NaN, rIII = Double.NaN;
        int matchedB, matchedC, pre; boolean gainsUsed; String gainsFrom = "";
        final Map<String, float[]> leads = new LinkedHashMap<>();
    }

    static Gold goldberger(LeadPacket[] ps, LeadGains.Set g) {
        Gold o = new Gold();
        try { goldInto(o, ps, g); } catch (RuntimeException e) { o.ok = false; o.leads.clear(); o.problems.add("The readings could not be compared (" + e.getClass().getSimpleName() + ")."); }
        return o;
    }

    private static void goldInto(Gold o, LeadPacket[] ps, LeadGains.Set g) {
        LeadPacket pa = find(ps, "I"), pb = find(ps, "III"), pc = find(ps, "aVF");
        String[] nm = { "A (lead I)", "B (lead III)", "C (aVF)" }; LeadPacket[] q = { pa, pb, pc }; boolean bad = false;
        for (int i = 0; i < 3; i++) { String u = usable(q[i]); if (!u.isEmpty()) { o.problems.add("Strap " + nm[i] + ": " + u + "."); bad = true; } }
        if (bad) return;
        o.la = pa.letter; o.lb = pb.letter; o.lc = pc.letter;
        if (!pa.key().equals(pb.key()) || !pa.key().equals(pc.key())) { o.problems.add("The readings do not belong to the same run (different run code or start time)."); return; }
        signCheck(o.problems, pa); signCheck(o.problems, pb);
        double[] mb = clocks(pa, pb), mc = clocks(pa, pc); o.matchedB = (int) mb[0]; o.matchedC = (int) mc[0];
        shareCheck(o.problems, pa, pb, mb); shareCheck(o.problems, pa, pc, mc);
        double[] xa = beat(pa, 1), xb = beat(pb, 1), xc = beat(pc, 1);
        int pre = pa.pre, len = xa.length; o.pre = pre;
        double[] sh = fitShifts(xa, pre, xb, pb.pre, xc, pc.pre);
        o.shB = sh[0]; o.shC = sh[1];
        double[] yb = SixLead.place(xb, pb.pre, sh[0], pre, len), yc = SixLead.place(xc, pc.pre, sh[1], pre, len);
        double[] f = fit(xa, yb, yc, pre - 30, pre + 31);
        o.a = f[0]; o.b = f[1];
        o.residQrsPct = residPct(xa, yb, yc, f, pre - 30, pre + 31);
        o.residBeatPct = residPct(xa, yb, yc, f, pre - 125, pre + 226);
        if (finite(f[2])) for (int i = 0; i < len; i++) yc[i] -= f[2];      // C's baseline put on A's and B's (the constant of the fit)
        o.wRaw = o.b != 0 ? o.a / o.b : Double.NaN;
        double gA = g == null ? Double.NaN : g.of(o.la), gB = g == null ? Double.NaN : g.of(o.lb);
        if (finite(gA) && finite(gB) && gA > 0 && gB > 0) { o.gainsUsed = true; o.gainsFrom = g.run + " " + when(g.runMs); o.w = o.wRaw * gA / gB; o.gCB = o.b; o.gCA = o.b * gB / gA; }
        else { o.w = o.wRaw; o.gCB = o.b; o.gCA = o.b; }
        double[] pred = new double[len]; for (int i = 0; i < len; i++) pred[i] = yb[i] + 0.5 * xa[i];
        o.rC = peak(yc, pre); o.rPred = peak(pred, pre); o.predRatio = o.rPred != 0 ? o.rC / o.rPred : Double.NaN; o.predCorr = corr(yc, pred, pre - 125, pre + 226);
        o.rI = peak(xa, pre); o.rIII = peak(yb, pre);
        o.leads.put("I (" + o.la + ")", toFloat(xa)); o.leads.put("III (" + o.lb + ")", toFloat(yb)); o.leads.put("aVF (" + o.lc + ")", toFloat(yc)); o.leads.put("I/2 + III", toFloat(pred));
        if (!(o.residQrsPct <= 25.0)) o.problems.add(String.format(Locale.UK, "Strap %s is not the mix of I and III it should be (%.0f %% left over): one RIGHT and one LEFT fingertip on %s's clasp, nothing else touching it.", o.lc, o.residQrsPct, o.lc));
        if (finite(o.w) && (o.w < 0.1 || o.w > 0.9)) o.problems.add(String.format(Locale.UK, "Strap %s's clasp was held almost only by the %s fingertip (w %.2f): press both fingertips on it equally.", o.lc, o.w > 0.5 ? "RIGHT" : "LEFT", o.w));
        if (finite(o.b) && (o.b < 0.7 || o.b > 1.4)) o.problems.add(String.format(Locale.UK, "Strap %s's gain against %s is %.2f: far from 1, check its contact.", o.lc, o.lb, o.b));
        o.ok = finite(o.w) && finite(o.residQrsPct);
    }

    private static boolean finite(double v) { return !Double.isNaN(v) && !Double.isInfinite(v); }
    /** "Sat 6 Dec 21:10" (this phone's time zone). */
    static String when(long ms) { return ms <= 0L ? "-" : new java.text.SimpleDateFormat("EEE d MMM HH:mm", Locale.UK).format(new java.util.Date(ms)); }

    /** {a, b, k} of the least-squares fit c = a x + b y + k over [lo, hi) (k takes up the baseline: each packet's baseline window sits at its own apex). */
    static double[] fit(double[] x, double[] y, double[] c, int lo, int hi) {
        double[][] m = new double[3][4];
        for (int i = Math.max(0, lo); i < Math.min(x.length, hi); i++) { double[] v = { x[i], y[i], 1.0 }; for (int p = 0; p < 3; p++) { for (int q = 0; q < 3; q++) m[p][q] += v[p] * v[q]; m[p][3] += v[p] * c[i]; } }
        double[] r = solve3(m);
        return r == null ? new double[] { Double.NaN, Double.NaN, Double.NaN } : r;
    }
    /** Gaussian elimination with partial pivoting of a 3 x 4 augmented matrix; null when singular. */
    static double[] solve3(double[][] m) {
        for (int c = 0; c < 3; c++) {
            int p = c; for (int r = c + 1; r < 3; r++) if (Math.abs(m[r][c]) > Math.abs(m[p][c])) p = r;
            if (!(Math.abs(m[p][c]) > 1e-12)) return null;
            double[] t = m[c]; m[c] = m[p]; m[p] = t;
            for (int r = 0; r < 3; r++) if (r != c) { double f = m[r][c] / m[c][c]; for (int k = c; k < 4; k++) m[r][k] -= f * m[c][k]; }
        }
        return new double[] { m[0][3] / m[0][0], m[1][3] / m[1][1], m[2][3] / m[2][2] };
    }
    /** The part of c that the fit f = {a, b, k} leaves, as a % of c's own RMS about its mean, over [lo, hi). */
    static double residPct(double[] x, double[] y, double[] c, double[] f, int lo, int hi) {
        double ss = 0, cm = 0; int n = 0;
        for (int i = Math.max(0, lo); i < Math.min(x.length, hi); i++) { cm += c[i]; n++; }
        if (n == 0) return Double.NaN; cm /= n; double cc = 0;
        for (int i = Math.max(0, lo); i < Math.min(x.length, hi); i++) { double e = c[i] - f[0] * x[i] - f[1] * y[i] - f[2]; ss += e * e; cc += (c[i] - cm) * (c[i] - cm); }
        return cc > 0 ? 100.0 * Math.sqrt(ss / cc) : Double.NaN;
    }

    /** {shift of y, shift of c} in ms (on x's time base) that minimise the least-squares residual of c = a x + b y over -60..+60 ms: 2 ms grid over +-40 ms each, then 0.25 ms over +-2 ms (searched together). */
    static double[] fitShifts(double[] x, int pre, double[] y, int preY, double[] c, int preC) {
        int lo = pre - 30, w = 61;
        double[] u = new double[w]; for (int i = 0; i < w; i++) u[i] = at(x, lo + i);
        double cy = 0, cc = 0, span = MAX_SHIFT_MS, step = 2.0;
        for (int level = 0; level < 2; level++) {
            int steps = (int) Math.round(span / step), ns = 2 * steps + 1;
            double[][] sy = new double[ns][w], sc = new double[ns][w];
            for (int s = 0; s < ns; s++) {
                double dy = (cy + (s - steps) * step) * FS / 1000.0, dc = (cc + (s - steps) * step) * FS / 1000.0;
                for (int i = 0; i < w; i++) { sy[s][i] = at(y, (lo + i - pre) - dy + preY); sc[s][i] = at(c, (lo + i - pre) - dc + preC); }
            }
            int by = steps, bc = steps; double best = Double.MAX_VALUE;
            double[] um = demean(u);
            for (int p = 0; p < ns; p++) {
                double[] ym = demean(sy[p]);      // the constant of the fit: every series about its own mean over the window
                double uu = 0, uy = 0, yy = 0; for (int i = 0; i < w; i++) { uu += um[i] * um[i]; uy += um[i] * ym[i]; yy += ym[i] * ym[i]; }
                double det = uu * yy - uy * uy; if (!(Math.abs(det) > 1e-12)) continue;
                for (int qq = 0; qq < ns; qq++) {
                    double[] cm = demean(sc[qq]);
                    double uc = 0, yc = 0, c2 = 0; for (int i = 0; i < w; i++) { uc += um[i] * cm[i]; yc += ym[i] * cm[i]; c2 += cm[i] * cm[i]; }
                    double a = (uc * yy - yc * uy) / det, b = (yc * uu - uc * uy) / det, res = (c2 - a * uc - b * yc) / Math.max(c2, 1e-12);
                    if (res < best) { best = res; by = p; bc = qq; }
                }
            }
            cy += (by - steps) * step; cc += (bc - steps) * step; span = 2.0; step = 0.25;
        }
        return new double[] { Math.max(-MAX_SHIFT_MS, Math.min(MAX_SHIFT_MS, cy)), Math.max(-MAX_SHIFT_MS, Math.min(MAX_SHIFT_MS, cc)) };
    }

    private static double[] demean(double[] x) { double m = 0; for (double v : x) m += v; m /= Math.max(1, x.length); double[] y = new double[x.length]; for (int i = 0; i < y.length; i++) y[i] = x[i] - m; return y; }

    // ------------------------------------------------------------------ noise blocks
    /** {0.5-5 Hz, 8-25 Hz, 48-52 Hz, blocks used} of a packet: medians over its blocks with contact (lead-on CONTACT_MIN or more, every band measured); NaN without blocks. */
    static double[] bands(LeadPacket p) {
        double[] out = { Double.NaN, Double.NaN, Double.NaN, 0 };
        if (p == null || p.noiseBlk == null) return out;
        int nb = p.noiseBlk.length / LeadPacket.BLK; double[][] v = new double[3][nb]; int m = 0;
        for (int b = 0; b < nb; b++) {
            float[] x = p.noiseBlk; int o = b * LeadPacket.BLK;
            if (Float.isNaN(x[o + 1]) || Float.isNaN(x[o + 2]) || Float.isNaN(x[o + 3]) || !(x[o + 4] >= CONTACT_MIN)) continue;
            for (int c = 0; c < 3; c++) v[c][m] = x[o + 1 + c];
            m++;
        }
        if (m == 0) return out;
        for (int c = 0; c < 3; c++) out[c] = median(Arrays.copyOf(v[c], m));
        out[3] = m;
        return out;
    }

    // ------------------------------------------------------------------ L10: the floor
    static final class Floor {
        boolean ok; final List<String> problems = new ArrayList<>();
        String la = ""; double rA = Double.NaN; int beatsA;
        final List<String> letters = new ArrayList<>(), roles = new ArrayList<>();     // every strap with bands: A first, then the floor straps
        final List<double[]> bands = new ArrayList<>();                                 // {lo, mid, hum, blocks} per letter
        final List<Avg> avgs = new ArrayList<>();                                       // per floor strap
        double sumPp = Double.NaN, sumPct = Double.NaN; double[] sum;                  // B + C (both floor straps)
        double handShare = Double.NaN, floorMid = Double.NaN, handShareLo = Double.NaN, floorLo = Double.NaN;
        final Map<String, float[]> leads = new LinkedHashMap<>(), floorLeads = new LinkedHashMap<>(); int pre = 200;
    }
    /** One floor strap's trace averaged on strap A's beats. */
    static final class Avg {
        String letter = ""; int beats; double lagMs = Double.NaN, ratio = Double.NaN, pp = Double.NaN, pct = Double.NaN, floorUv = Double.NaN; boolean found; double[] avg500;
        double loClean = Double.NaN, midClean = Double.NaN; int blocks;      // the floor's 0.67-5 Hz and 8-25 Hz noise with the ECG left taken out (its average at every beat), median over 10 s blocks
    }

    static Floor floor(LeadPacket[] ps) {
        Floor o = new Floor();
        try { floorInto(o, ps); } catch (RuntimeException e) { o.ok = false; o.problems.add("The readings could not be compared (" + e.getClass().getSimpleName() + ")."); }
        return o;
    }

    private static void floorInto(Floor o, LeadPacket[] ps) {
        LeadPacket pa = find(ps, "I");
        String u = usable(pa);
        if (!u.isEmpty()) { o.problems.add("Strap A (lead I, the beat times): " + u + "."); }
        List<LeadPacket> fl = new ArrayList<>(); if (ps != null) for (LeadPacket p : ps) if (p != null && isFloor(p.role)) fl.add(p);
        if (fl.isEmpty()) { o.problems.add("No floor strap's packet has arrived (B and C)."); }
        if (pa != null) {
            o.la = pa.letter; o.letters.add(pa.letter); o.roles.add(pa.role); o.bands.add(bands(pa));
            if (u.isEmpty()) { double[] xa = beat(pa, 1); o.rA = peak(xa, pa.pre); o.beatsA = pa.beatS.length; o.pre = pa.pre; o.leads.put("I (" + pa.letter + ")", toFloat(xa)); signCheck(o.problems, pa); }
        }
        for (LeadPacket p : fl) {
            o.letters.add(p.letter); o.roles.add(p.role); o.bands.add(bands(p));
            if (!u.isEmpty()) continue;
            if (!pa.key().equals(p.key())) { o.problems.add("Strap " + p.letter + "'s packet is of another run."); continue; }
            Avg av = average(pa, p);
            if (av == null) { o.problems.add("Strap " + p.letter + " carries no trace to average (sent by a version before 0.119.0?)."); continue; }
            if (!Double.isNaN(o.rA) && o.rA != 0) av.pct = 100.0 * av.pp / Math.abs(o.rA);
            o.avgs.add(av);
            if (av.avg500 != null) o.floorLeads.put("floor " + p.letter, toFloat(av.avg500));
            if (av.beats < MIN_BEATS) o.problems.add("Strap " + p.letter + "'s trace covered only " + av.beats + " of strap " + pa.letter + "'s beats.");
        }
        if (o.avgs.size() == 2 && o.avgs.get(0).avg500 != null && o.avgs.get(1).avg500 != null) {
            double[] s = new double[o.avgs.get(0).avg500.length]; for (int i = 0; i < s.length; i++) s[i] = o.avgs.get(0).avg500[i] + o.avgs.get(1).avg500[i];
            o.sum = s; o.sumPp = maxIn(s, 200) - minIn(s, 200);
            if (!Double.isNaN(o.rA) && o.rA != 0) o.sumPct = 100.0 * o.sumPp / Math.abs(o.rA);
            o.floorLeads.put("B + C", toFloat(s));
        }
        // the hand's share: A's noise power that the floor straps do not have
        double fm = 0, fl0 = 0; int nf = 0;
        for (Avg av : o.avgs) if (!Double.isNaN(av.midClean) && !Double.isNaN(av.loClean)) { fm += av.midClean * av.midClean; fl0 += av.loClean * av.loClean; nf++; }      // the floor without the ECG left on it
        if (nf > 0 && !o.bands.isEmpty()) {
            o.floorMid = Math.sqrt(fm / nf); o.floorLo = Math.sqrt(fl0 / nf);
            double[] ba = o.bands.get(0);
            if (!Double.isNaN(ba[1]) && ba[1] > 0) o.handShare = Math.max(0, Math.min(100, 100.0 * (1 - o.floorMid * o.floorMid / (ba[1] * ba[1]))));
            if (!Double.isNaN(ba[0]) && ba[0] > 0) o.handShareLo = Math.max(0, Math.min(100, 100.0 * (1 - o.floorLo * o.floorLo / (ba[0] * ba[0]))));
        } else if (!fl.isEmpty()) o.problems.add("The floor straps' traces held no 10 s block long enough to measure their noise.");
        o.ok = u.isEmpty() && !o.avgs.isEmpty();
    }

    /** Strap time (s from p's strapStart) -> fractional trace index; NaN outside the trace. */
    private static double index(LeadPacket p, double t, double off) {
        float[] st = p.trSecT; int fs = p.trFs; int s0 = (int) Math.floor(t - off);
        for (int s = s0 - 1; s <= s0 + 1; s++) { if (s < 0 || s >= st.length || Float.isNaN(st[s])) continue; double d = t - st[s]; if (d >= -1e-6 && d < 1.0 + 1e-6) return s * fs + d * fs; }
        return Double.NaN;
    }
    private static double avgAt(double[] tr, double[] c, double lag, int j0, int j1, double[] out, int[] used) {
        double[] sum = new double[j1 - j0]; int n = 0;
        for (double ci : c) {
            if (Double.isNaN(ci)) continue;
            double p0 = ci + lag; int a0 = (int) Math.floor(p0 + j0), a1 = (int) Math.ceil(p0 + j1);
            if (a0 < 0 || a1 >= tr.length) continue;
            boolean ok = true; for (int k = a0; k <= a1 && ok; k++) if (Double.isNaN(tr[k])) ok = false;
            if (!ok) continue;
            for (int j = j0; j < j1; j++) sum[j - j0] += at(tr, p0 + j);
            n++;
        }
        if (used != null) used[0] = n;
        if (n == 0) return Double.NaN;
        double ss = 0; for (int j = 0; j < sum.length; j++) { sum[j] /= n; ss += sum[j] * sum[j]; if (out != null) out[j] = sum[j]; }
        return Math.sqrt(ss / sum.length);
    }

    /** The floor trace of p averaged on strap a's beat times (the lag between the strap clocks searched, see the header); null without a trace. */
    static Avg average(LeadPacket a, LeadPacket p) {
        float[] tf = p.trace();
        if (tf == null || a.beatS == null || a.beatS.length == 0) return null;
        int fs = p.trFs; double[] tr = new double[tf.length]; for (int i = 0; i < tr.length; i++) tr[i] = tf[i];
        // the 8-25 Hz band of the trace, stretch by stretch (2 s or more), for the search
        double[] band = new double[tr.length]; Arrays.fill(band, Double.NaN);
        int i = 0;
        while (i < tr.length) {
            if (Double.isNaN(tr[i])) { i++; continue; }
            int j = i; while (j < tr.length && !Double.isNaN(tr[j])) j++;
            if (j - i >= 2 * fs) { double[] z = LeadBeat.Bq.run(LeadBeat.Bq.lp(25.0, fs), LeadBeat.Bq.run(LeadBeat.Bq.hp(8.0, fs), Arrays.copyOfRange(tr, i, j))); for (int k = fs / 4; k < z.length - fs / 4; k++) band[i + k] = z[k]; }
            i = j;
        }
        double[] offs = new double[p.trSecT.length]; int no = 0; for (int s = 0; s < p.trSecT.length; s++) if (!Float.isNaN(p.trSecT[s])) offs[no++] = p.trSecT[s] - s;
        double off = median(Arrays.copyOf(offs, no));
        double d0 = a.strapStart - p.strapStart;
        double[] c = new double[a.beatS.length]; for (int k = 0; k < c.length; k++) c[k] = index(p, a.beatS[k] + d0, off);
        int q = (int) Math.round(0.060 * fs), L = (int) Math.round(LAG_S * fs);
        double[] stat = new double[2 * L + 1]; int best = 0;
        for (int l = -L; l <= L; l++) { stat[l + L] = avgAt(band, c, l, -q, q + 1, null, null); if (!Double.isNaN(stat[l + L]) && (Double.isNaN(stat[best]) || stat[l + L] > stat[best])) best = l + L; }
        double bl = best - L, bs = stat[best];
        for (double f = -1.0; f <= 1.0 + 1e-9; f += 0.25) { double v = avgAt(band, c, best - L + f, -q, q + 1, null, null); if (v > bs) { bs = v; bl = best - L + f; } }
        double[] fin = stat.clone(); int nf = 0; for (double v : stat) if (!Double.isNaN(v)) fin[nf++] = v;
        Avg av = new Avg(); av.letter = p.letter;
        av.floorUv = median(Arrays.copyOf(fin, nf)); av.ratio = av.floorUv > 0 ? bs / av.floorUv : Double.NaN; av.found = av.ratio >= DETECT_X;
        av.lagMs = 1000.0 * bl / fs;
        int j0 = (int) Math.round(-0.40 * fs), j1 = (int) Math.round(0.75 * fs);
        double[] w = new double[j1 - j0]; int[] used = { 0 };
        avgAt(tr, c, bl, j0, j1, w, used); av.beats = used[0];
        if (used[0] > 0) {
            double[] cb = cleanBands(tr, c, bl, w, j0, fs); av.loClean = cb[0]; av.midClean = cb[1]; av.blocks = (int) cb[2];
            // on the 500 Hz time base of the panels (pre 200 = the beat time)
            double[] y = new double[576];
            for (int k = 0; k < y.length; k++) { double tpos = (k - 200) / 500.0 * fs - j0; y[k] = at(w, tpos); }
            double base = median(Arrays.copyOfRange(y, 200 - 75, 200 - 49)); for (int k = 0; k < y.length; k++) y[k] -= base;
            av.avg500 = y; av.pp = maxIn(y, 200) - minIn(y, 200);
        }
        return av;
    }

    /** The floor trace's noise without the ECG left: the average w (from index j0 about each beat, at lag) taken off at every beat (each sample by its nearest beat), then per stretch of 4 s or more 0.67-5 Hz and
     *  8-25 Hz (zero-phase, 1 s edges left out), RMS per 10 s block (at least half of it kept), medians over the blocks: {lo, mid, blocks}. */
    static double[] cleanBands(double[] tr, double[] c, double lag, double[] w, int j0, int fs) {
        int n = tr.length; double[] r = tr.clone();
        double[] cs = c.clone(); Arrays.sort(cs); int m = 0; for (double v : cs) if (!Double.isNaN(v)) cs[m++] = v + lag; cs = Arrays.copyOf(cs, m);
        for (int q = 0; q < m; q++) {
            double lo = q > 0 ? (cs[q - 1] + cs[q]) / 2 : cs[q] + j0, hi = q + 1 < m ? (cs[q] + cs[q + 1]) / 2 : cs[q] + j0 + w.length - 1;
            lo = Math.max(lo, cs[q] + j0); hi = Math.min(hi, cs[q] + j0 + w.length - 1);
            for (int k = (int) Math.ceil(lo); k <= Math.floor(hi) && k < n; k++) if (k >= 0 && !Double.isNaN(r[k])) r[k] -= at(w, k - cs[q] - j0);
        }
        return traceBands(r, fs);
    }
    /** {0.67-5 Hz, 8-25 Hz, blocks} of a trace at fs (NaN = no sample): per stretch of 4 s or more, zero-phase, 1 s edges left out, RMS per 10 s block with half of it kept, medians over the blocks. */
    static double[] traceBands(double[] x, int fs) {
        int n = x.length; double[][] band = new double[2][n]; for (double[] b : band) Arrays.fill(b, Double.NaN);
        int i = 0;
        while (i < n) {
            if (Double.isNaN(x[i])) { i++; continue; }
            int j = i; while (j < n && !Double.isNaN(x[j])) j++;
            if (j - i >= 4 * fs) {
                double[] z = Arrays.copyOfRange(x, i, j);
                double[][] y = { LeadBeat.Bq.run(LeadBeat.Bq.lp(5.0, fs), LeadBeat.Bq.run(LeadBeat.Bq.hp(0.67, fs), z)), LeadBeat.Bq.run(LeadBeat.Bq.lp(25.0, fs), LeadBeat.Bq.run(LeadBeat.Bq.hp(8.0, fs), z)) };
                for (int c = 0; c < 2; c++) for (int k = fs; k < z.length - fs; k++) band[c][i + k] = y[c][k];
            }
            i = j;
        }
        int bs = 10 * fs, nb = (n + bs - 1) / bs; double[][] v = new double[2][nb]; int m = 0;
        for (int b = 0; b < nb; b++) {
            int lo = b * bs, hi = Math.min(n, lo + bs); double[] rms = new double[2]; boolean ok = true;
            for (int c = 0; c < 2; c++) { double ss = 0; int k2 = 0; for (int k = lo; k < hi; k++) if (!Double.isNaN(band[c][k])) { ss += band[c][k] * band[c][k]; k2++; } if (k2 < (hi - lo) / 2 || k2 == 0) ok = false; else rms[c] = Math.sqrt(ss / k2); }
            if (ok) { v[0][m] = rms[0]; v[1][m] = rms[1]; m++; }
        }
        return m == 0 ? new double[] { Double.NaN, Double.NaN, 0 } : new double[] { median(Arrays.copyOf(v[0], m)), median(Arrays.copyOf(v[1], m)), m };
    }

    // ------------------------------------------------------------------ L11: hands-free lead I
    static final class Arms {
        String l8Key = ""; long l8Ms; final List<String> letters = new ArrayList<>(); final List<double[]> noise = new ArrayList<>();      // {this run, L8 run} beat-to-beat noise uV per letter
        final List<double[]> bands = new ArrayList<>(), l8Bands = new ArrayList<>();                                                    // this run's and the L8 run's bands per letter
        double meanRatio = Double.NaN; boolean quieter, byBand;      // byBand: the ratio is of the 8-25 Hz noise (both runs carry noise blocks), else of the beat-to-beat noise
    }
    static final double QUIETER = 0.9;

    /** This run's noise against the newest L8 run among all (the packets this copy holds). */
    static Arms arms(LeadPacket[] ps, List<LeadPacket> all) {
        Arms o = new Arms();
        if (ps == null) return o;
        long best = Long.MIN_VALUE; String key = "";
        if (all != null) for (LeadPacket p : all) if (p != null && "L8".equals(p.run)) { long t = p.triAt > 0 ? p.triAt : p.startMs; if (t > best) { best = t; key = p.key(); } }
        o.l8Key = key; o.l8Ms = key.isEmpty() ? 0L : best;
        List<LeadPacket> qs = new ArrayList<>(); boolean band = true; int pairs = 0;
        for (LeadPacket p : ps) {
            if (p == null) continue;
            LeadPacket q = null; if (!key.isEmpty()) for (LeadPacket x : all) if (key.equals(x.key()) && p.letter.equals(x.letter)) q = x;
            o.letters.add(p.letter); o.noise.add(new double[] { p.noiseUv, q == null ? Double.NaN : q.noiseUv }); o.bands.add(bands(p)); o.l8Bands.add(bands(q)); qs.add(q);
            if (q != null) { pairs++; if (Double.isNaN(o.bands.get(o.bands.size() - 1)[1]) || Double.isNaN(o.l8Bands.get(o.l8Bands.size() - 1)[1])) band = false; }
        }
        o.byBand = pairs > 0 && band;
        double lr = 0; int n = 0;
        for (int i = 0; i < o.letters.size(); i++) {
            if (qs.get(i) == null) continue;
            double a = o.byBand ? o.bands.get(i)[1] : o.noise.get(i)[0], b = o.byBand ? o.l8Bands.get(i)[1] : o.noise.get(i)[1];
            if (a > 0 && b > 0) { lr += Math.log(a / b); n++; }
        }
        if (n > 0) { o.meanRatio = Math.exp(lr / n); o.quieter = o.meanRatio <= QUIETER; }
        return o;
    }

    // ------------------------------------------------------------------ L12: chest leads, no wire
    static final class Chest {
        boolean ok; final List<String> problems = new ArrayList<>(); String run = "", siteB = "", siteC = "", la = "", lb = "", lc = "";
        String refRun = "", refKey = ""; long refMs, runMs; double corrI = Double.NaN, gainI = Double.NaN, shiftI = Double.NaN;
        double rB = Double.NaN, sB = Double.NaN, rC = Double.NaN, sC = Double.NaN; int pre;
        SixLead.Result ref; final Map<String, float[]> leads = new LinkedHashMap<>(); final Map<String, float[]> chest = new LinkedHashMap<>();
    }
    static final String[] LIMB_RUNS = { "L1", "L7", "L9" };

    /** The run's time: the shared start, else the earliest reading start of its packets. */
    static long runMs(List<LeadPacket> ps) { long t = Long.MAX_VALUE; for (LeadPacket p : ps) if (p != null) t = Math.min(t, p.triAt > 0 ? p.triAt : p.startMs); return t == Long.MAX_VALUE ? 0L : t; }
    static boolean sameDay(long a, long b, TimeZone tz) {
        Calendar x = Calendar.getInstance(tz == null ? TimeZone.getDefault() : tz, Locale.UK), y = Calendar.getInstance(tz == null ? TimeZone.getDefault() : tz, Locale.UK);
        x.setTimeInMillis(a); y.setTimeInMillis(b);
        return x.get(Calendar.YEAR) == y.get(Calendar.YEAR) && x.get(Calendar.DAY_OF_YEAR) == y.get(Calendar.DAY_OF_YEAR);
    }
    /** The limb packets of the newest L1 / L7 / L9 run of the same day as dayMs (L9 without its aVF strap); null when there is none. key[0] / ms[0] receive its key and time. */
    static List<LeadPacket> limbRef(List<LeadPacket> all, long dayMs, TimeZone tz, String[] key, long[] ms) {
        if (all == null) return null;
        Map<String, List<LeadPacket>> by = new LinkedHashMap<>();
        for (LeadPacket p : all) {
            if (p == null) continue; boolean limb = false; for (String r : LIMB_RUNS) if (r.equals(p.run)) limb = true;
            if (!limb || "aVF".equals(kind(p.role))) continue;
            List<LeadPacket> l = by.get(p.key()); if (l == null) { l = new ArrayList<>(); by.put(p.key(), l); } l.add(p);
        }
        List<LeadPacket> best = null; long bt = Long.MIN_VALUE; String bk = "";
        for (Map.Entry<String, List<LeadPacket>> e : by.entrySet()) {
            List<LeadPacket> l = e.getValue(); if (l.size() < 2) continue;
            long t = runMs(l); if (!sameDay(t, dayMs, tz) || t <= bt) continue;
            boolean hasIII = false; for (LeadPacket p : l) if ("III".equals(SixLead.leadOf(p.role))) hasIII = true;
            if (!hasIII) continue;
            best = l; bt = t; bk = e.getKey();
        }
        if (best != null) { java.util.Collections.sort(best, new java.util.Comparator<LeadPacket>() { @Override public int compare(LeadPacket a, LeadPacket b) { return a.letter.compareTo(b.letter); } }); if (key != null) key[0] = bk; if (ms != null) ms[0] = bt; }
        return best;
    }

    static Chest chest(LeadPacket[] ps, List<LeadPacket> all, TimeZone tz) {
        Chest o = new Chest();
        try { chestInto(o, ps, all, tz); } catch (RuntimeException e) { o.ok = false; o.leads.clear(); o.chest.clear(); o.problems.add("The readings could not be joined (" + e.getClass().getSimpleName() + ")."); }
        return o;
    }

    private static void chestInto(Chest o, LeadPacket[] ps, List<LeadPacket> all, TimeZone tz) {
        LeadPacket pa = find(ps, "I"), pb = find(ps, "V-RA"), pc = find(ps, "V-LA");
        if (pa == null || !usable(pa).isEmpty()) { o.problems.add("Strap A (lead I): " + usable(pa) + "."); return; }
        o.run = pa.run; o.la = pa.letter; o.runMs = pa.triAt > 0 ? pa.triAt : pa.startMs;
        signCheck(o.problems, pa);
        List<LeadPacket> have = new ArrayList<>(); for (LeadPacket p : ps) if (p != null) have.add(p); o.runMs = runMs(have);
        String[] k = { "" }; long[] t = { 0L };
        List<LeadPacket> ref = limbRef(all, o.runMs, tz, k, t);
        if (ref == null) { o.problems.add("No L1, L7 or L9 run of the same day in this copy: lead III is needed for the Wilson chest leads. Run one of them today, then open this result again."); return; }
        SixLead.Result r = SixLead.join(ref.toArray(new LeadPacket[0]));
        if (!r.ok || r.leads == null || !r.leads.containsKey("I") || !r.leads.containsKey("III")) { o.problems.add("The limb run " + ref.get(0).run + " of the same day could not be joined, so lead III is missing."); return; }
        o.ref = r; o.refKey = k[0]; o.refMs = t[0]; o.refRun = ref.get(0).run; o.pre = r.pre;
        double[] refI = toDouble(r.leads.get("I")), refIII = toDouble(r.leads.get("III")); int pre = r.pre, len = refI.length;
        double[] xa = beat(pa, 1);
        o.shiftI = bestShift(refI, pre, xa, pa.pre);
        double[] iNow = SixLead.place(xa, pa.pre, o.shiftI, pre, len);
        o.corrI = corr(refI, iNow, pre - 125, pre + 226);
        double ab = 0, aa = 0; for (int i = pre - 30; i <= pre + 30; i++) { ab += refI[i] * iNow[i]; aa += refI[i] * refI[i]; } o.gainI = aa > 0 ? ab / aa : Double.NaN;
        if (!(o.corrI >= 0.95)) o.problems.add(String.format(Locale.UK, "Lead I of this run matches lead I of run %s only %.2f: the posture or contact changed, so its lead III may not fit.", o.refRun, o.corrI));
        if (finite(o.gainI) && Math.abs(o.gainI - 1) > 0.15) o.problems.add(String.format(Locale.UK, "Lead I is %.0f %% %s here than in run %s (contact or posture): lead III is used as recorded there.", Math.abs(o.gainI - 1) * 100, o.gainI > 1 ? "larger" : "smaller", o.refRun));
        o.leads.put("I", toFloat(iNow)); o.leads.put("III", toFloat(refIII));
        boolean any = false;
        for (LeadPacket p : new LeadPacket[] { pb, pc }) {
            if (p == null) continue;
            String uu = usable(p); if (!uu.isEmpty()) { o.problems.add("Strap " + p.letter + " (" + siteOf(p.role) + "): " + uu + "."); continue; }
            if (!p.key().equals(pa.key())) { o.problems.add("Strap " + p.letter + "'s packet is of another run."); continue; }
            double[] m = clocks(pa, p); shareCheck(o.problems, pa, p, m);
            double[] x = beat(p, 1);
            double d = energyShift(xa, pa.pre, x, p.pre);
            double[] y = SixLead.place(x, p.pre, o.shiftI + d, pre, len), v = new double[len];
            boolean right = "V-RA".equals(kind(p.role));
            for (int i = 0; i < len; i++) v[i] = right ? y[i] - (2 * iNow[i] + refIII[i]) / 3.0 : y[i] - (refIII[i] - iNow[i]) / 3.0;
            String site = siteOf(p.role);
            o.chest.put(site, toFloat(v)); o.leads.put(site, toFloat(v));
            if (right) { o.siteB = site; o.lb = p.letter; o.rB = maxIn(v, pre); o.sB = minIn(v, pre); } else { o.siteC = site; o.lc = p.letter; o.rC = maxIn(v, pre); o.sC = minIn(v, pre); }
            any = true;
        }
        if (any) o.problems.add("Chest pods laid on lead I by the QRS energy centre (an assumption, as in L6): a chest lead can be off by 10-30 ms, and then its size too, because the arm term is taken away at the wrong moment (on a model heart up to 40 % for V4).");
        o.ok = any;
    }
    private static double[] toDouble(float[] f) { double[] d = new double[f.length]; for (int i = 0; i < d.length; i++) d[i] = f[i]; return d; }

    // ------------------------------------------------------------------ the no-wire 12 leads
    static final class Twelve {
        final Map<String, float[]> leads = new LinkedHashMap<>(); final Map<String, String> kind = new LinkedHashMap<>(); int pre = 200; String refRun = "", refKey = ""; long refMs; final List<String> missing = new ArrayList<>(); boolean mixedRefs;
    }
    /** The limb leads of the newest limb run and V1 .. V6 from the newest L12a, L12b, L12c whose limb run is that run (or of the same day). */
    static Twelve twelve(List<LeadPacket> all, TimeZone tz) {
        Twelve o = new Twelve();
        if (all == null) return o;
        Map<String, Chest> got = new LinkedHashMap<>(); String refKey = null;
        for (String code : TriGo.PAIRS) {
            long best = Long.MIN_VALUE; String key = "";
            for (LeadPacket p : all) if (p != null && code.equals(p.run)) { long t = p.triAt > 0 ? p.triAt : p.startMs; if (t > best) { best = t; key = p.key(); } }
            if (key.isEmpty()) { o.missing.add(code + " (" + TriGo.pairText(code) + ")"); continue; }
            List<LeadPacket> ks = LeadStore.keyOf(all, key);
            Chest c = chest(ks.toArray(new LeadPacket[0]), all, tz);
            if (!c.ok) { o.missing.add(code + " (" + TriGo.pairText(code) + "): " + (c.problems.isEmpty() ? "no result" : c.problems.get(0))); continue; }
            got.put(code, c);
            if (refKey == null) refKey = c.refKey; else if (!refKey.equals(c.refKey)) o.mixedRefs = true;
        }
        if (got.isEmpty()) return o;
        Chest first = got.values().iterator().next();
        SixLead.Result r = first.ref; o.pre = r.pre; o.refRun = first.refRun; o.refKey = first.refKey; o.refMs = first.refMs;
        for (String l : new String[] { "I", "II", "III", "aVR", "aVL", "aVF" }) if (r.leads.containsKey(l)) { o.leads.put(l, r.leads.get(l)); o.kind.put(l, r.kind == null ? "derived" : String.valueOf(r.kind.get(l))); }
        for (int v = 1; v <= 6; v++) for (Chest c : got.values()) { float[] x = c.chest.get("V" + v); if (x != null && !o.leads.containsKey("V" + v)) { o.leads.put("V" + v, x); o.kind.put("V" + v, "derived"); } }
        return o;
    }
}
