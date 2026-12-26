package com.noop.mgecg;

// FILE VERSION 0.155.0 (25 Dec 2026): (CHEST3) NEW. One averaged beat in 12 leads from ONE lying session: the guided recordings (LeadClip: one clip, or own clip) or the old one-strap list (LeadPads.STEPS).
//   ONE CLIP. The three clasps share one pad V: A = LA - V, B = RA - V, C = LL - V. V against Wilson's middle = -(A + B + C) / 3; I = A - B, II = C - B, every one from beats of the same moment. On the arm pad A is lead I and C lead II
//     directly. The steps from pad to pad (V1 - V2, V2 - V3 ...) are the same signal in all three straps: they give each strap's size against A and its last fraction of a millisecond.
//   OWN CLIP. A = I, C = III, B = RA - V: V = -B - (2 I + III) / 3.   OLD LIST. The same with B = V - RA: V = B - (2 I + III) / 3; its runs are tied by lead I and the straps' sizes are taken as equal.
//   A PLACE IS NOT SHOWN when its own lead I (A - B) does not match the session's (shape SHOW_R, size within SHOW_SIZE), nothing at all when the straps do not agree. Two recordings of one session are pooled.
//   BEATS. Each strap's averaged beat (as recorded, 0.67 to 40 Hz), its own high-pass undone as EcgIntervals does for one lead (undoHighPass at STRAP_HP_FC_HZ, on the part of the window that ends before the next P wave), zero = the
//     level 80 to 60 ms before the spike.
//   TIME. Two straps that share an electrode or an arm carry the same noise between the beats; the shift at which that noise fits best is the true time between their averaged beats (noiseLag). The straps' clocks drift as straight lines, so one line through all places of a recording settles each. Too little noise: the main beats are laid on each other and the lead says so (assumed).
//   NOTHING IS GUESSED: a chest lead with no pad under it stays empty. Pure Java (Build155CTest); nothing is stored or sent; SixLead, LeadBridge and the packets are not changed.

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

final class Lead12 {
    private Lead12() { }

    static final int FS = 500, PRE = 200, LEN = 576, MIN_BEATS = 20;
    static final String[] LIMB = { "I", "II", "III", "aVR", "aVL", "aVF" }, CHEST = { "V1", "V2", "V3", "V4", "V5", "V6" };
    /** The standard sheet: three rows of four. */
    static final String[][] SHEET = { { "I", "aVR", "V1", "V4" }, { "II", "aVL", "V2", "V5" }, { "III", "aVF", "V3", "V6" } };
    static final String LEWIS = "Lewis";
    static final double NOISE_R = 0.15, HALVES_MS = 2.0, TIE_R = 0.90, SAME_R = 0.95, FAST = 80, AGREE_R = 0.97, REFUSE_R = 0.90, SHOW_R = 0.98, SHOW_SIZE = 0.05, REPEAT_R = 0.97;
    static final String TOUCH = "Strap B showed beats on the arm pad, where it should be flat: a clasp, a croc or the join touched skin. Tape it and record again; the chest leads here may be too small.";
    static final double TOUCH_NO = 0.10; static final String TOUCH_REFUSED = "Strap B showed much of strap A's beat on the arm pad, where it should be flat: a clasp, a croc or the join touches skin. No 12 leads are shown. Tape it, run the test again and record again.";
    static final String WRONG_PAD = "Strap C's lead is on the wrong arm: it belongs on the pad on YOUR LEFT forearm. No 12 leads are shown. Move it and record again.";
    static final String REFUSED = "The straps do not agree, so no 12 leads are shown. Check the leads and the foil and record again, or use the next way in the gel-pad session.";
    static final long GAP_MS = 60L * 60000L, SPAN_MS = 3L * 3600000L, FAR_MS = 30L * 60000L;

    static final class Lead {
        String name = ""; float[] uv; boolean measured, assumed; int beats, runs; double noiseUv = Double.NaN;      // measured = a strap on it; assumed = its place in time rests on the middle of the main beat; noiseUv = of the averaged beat
    }
    /** One lead that two runs hold: how alike (r) and how large the second is against the first. */
    static final class Again { String name = ""; double r, size, minutes; boolean sameSpot; }
    static final class Result {
        final Map<String, Lead> leads = new LinkedHashMap<>(); final List<Again> again = new ArrayList<>(); final List<String> checks = new ArrayList<>(), notes = new ArrayList<>(), codes = new ArrayList<>();
        long fromMs, toMs; int pre = PRE, end = LEN, runs, places; boolean own, top, failed; final java.util.TreeSet<String> lost = new java.util.TreeSet<>(); double hrLo = 999, hrHi = 0, sizeB = Double.NaN, sizeC = Double.NaN, agree = Double.NaN;      // places > 0 = a guided recording, lost = its places that gave nothing; sizeB, sizeC = what B and C were multiplied with; agree = likeness of the straps
        boolean ok() { return leads.containsKey("II") && chest() > 0; }
        int chest() { int n = 0; for (String v : CHEST) if (leads.containsKey(v)) n++; return n; }
        double hr() { return hrHi > 0 ? (hrLo + hrHi) / 2 : 0; }
        List<String> missing() { List<String> l = new ArrayList<>(); for (String v : CHEST) if (!leads.containsKey(v)) l.add(v); return l; }
    }

    // ------------------------------------------------------------------ one strap of one run
    static final class Sig { String name = "", letter = ""; double[] y; int end; double noise, shiftMs; boolean assumed; LeadPacket p; }
    static final class Run { String key = "", code = ""; long ms; final List<Sig> s = new ArrayList<>(); double tieMs; boolean tied, assumed; Sig get(String n) { for (Sig x : s) if (x.name.equals(n)) return x; return null; } boolean limb() { return get("I") != null && get("III") != null; } }

    /** "I", "III", "V4", "Lewis" from the role a packet carries; "" = none of them. */
    static String nameOf(String role) {
        if (role == null) return ""; int k = role.indexOf(':'); String h = (k < 0 ? role : role.substring(0, k)).trim();
        if (h.equals("I") || h.equals("III") || h.equals(LEWIS)) return h;
        return h.matches("V[1-6] minus RA") ? h.substring(0, 2) : "";
    }
    /** +1 = both leads end on the right arm (the same noise the same way up), -1 = leads I and III (the left arm, upside down), 0 = nothing shared. */
    static int shared(String a, String b) {
        boolean ra = (a.equals("I") || a.startsWith("V")) && (b.equals("I") || b.startsWith("V"));
        return ra ? 1 : a.equals("I") && b.equals("III") || a.equals("III") && b.equals("I") ? -1 : 0;
    }
    /** The window ends 200 ms before the next beat (its P wave stays out); not under 300 ms after the spike. */
    static int endFor(double hr) { return hr > 0 ? Math.max(PRE + 150, Math.min(LEN, PRE + (int) (60.0 / hr * FS) - 100)) : LEN; }
    static Sig sig(LeadPacket p) {
        String n = p == null ? "" : nameOf(p.role); if (n.isEmpty() || p.avgUv == null || p.fs != FS || p.pre != PRE || p.avgUv.length != LEN || p.beatS == null || p.beatS.length < MIN_BEATS) return null;
        Sig s = new Sig(); s.name = n; s.letter = p.letter; s.p = p; s.end = endFor(p.hr); double[] x = new double[s.end]; 
        for (int i = 0; i < x.length; i++) { x[i] = p.avgUv[i]; if (Double.isNaN(x[i]) || Double.isInfinite(x[i])) return null; }
        double fc = EcgIntervals.STRAP_HP_FC_HZ; double[] u = fc > 0 ? EcgIntervals.undoHighPass(x, fc) : x;
        s.y = new double[LEN]; for (int i = 0; i < LEN; i++) s.y[i] = u[Math.min(i, u.length - 1)]; level(s.y);
        s.noise = p.noiseUv * 1.25 / Math.sqrt(p.beatS.length); return s;
    }
    static void level(double[] y) { double z = med(Arrays.copyOfRange(y, PRE - 40, PRE - 29)); for (int i = 0; i < y.length; i++) y[i] -= z; }
    static double med(double[] v) { double[] c = v.clone(); Arrays.sort(c); int n = c.length; return n == 0 ? Double.NaN : n % 2 == 1 ? c[n / 2] : (c[n / 2 - 1] + c[n / 2]) / 2; }

    // ------------------------------------------------------------------ time between two straps
    /** How much later the main mark of q stands than p's, from the noise both share between the beats (T end to the next P wave, 4 Hz and up): { ms, r, halves apart ms, the marks' distance on the two clocks (s) at the middle of the run, that middle (s, p's clock) }; null = too few beats in common. */
    static double[] noiseLag(LeadPacket p, LeadPacket q) { return noiseLag(p, q, Double.NaN); }
    /** known = how far q's clock stands from p's (s) when it is known from the other places (a steady heart fits one beat too early or late almost as well); NaN = found here. */
    static double[] noiseLag(LeadPacket p, LeadPacket q, double known) {
        float[][] wp = p.windows(), wq = q.windows(); if (wp == null || wq == null || wp[0].length != LEN || wq[0].length != LEN) return null;
        double d0 = q.strapStart - p.strapStart, off = known; if (Double.isNaN(off)) { double[] m = SixLead.matchClocks(p.beatS, p.strapStart, q.beatS, q.strapStart); if (m[0] < MIN_BEATS) return null; off = m[1] / 1000; } List<double[]> l = new ArrayList<>();
        for (int i = 0; i < wp.length; i++) { int b = -1; double be = 0.025; for (int k = 0; k < wq.length; k++) { double e = Math.abs(q.beatS[k] + d0 - off - p.beatS[i]); if (e < be) { be = e; b = k; } } if (b >= 0) l.add(new double[] { i, b, p.beatS[i], q.beatS[b] + d0 - off - p.beatS[i] }); }
        int n = l.size(); if (n < MIN_BEATS) return null;
        double sx = 0, sy = 0, sxx = 0, sxy = 0; for (double[] t : l) { sx += t[2]; sy += t[3]; sxx += t[2] * t[2]; sxy += t[2] * t[3]; }      // the clocks as a straight line; what is left is each beat's own rounding
        double den = n * sxx - sx * sx, b1 = den > 0 ? (n * sxy - sx * sy) / den : 0, a0 = (sy - b1 * sx) / n;
        int s0 = PRE + 190, s1 = Math.min(LEN - 12, PRE + (int) (60.0 / Math.max(p.hr, q.hr) * FS) - 130); if (!(Math.max(p.hr, q.hr) > 0) || s1 - s0 < 60) return null;
        double[][] rp = rest(wp), rq = rest(wq); double[] np = new double[n], nq = new double[n];
        for (int i = 0; i < n; i++) { double[] x = rp[(int) l.get(i)[0]], y = rq[(int) l.get(i)[1]]; for (int k = s0; k < s1; k++) { np[i] += x[k] * x[k]; nq[i] += y[k] * y[k]; } np[i] = Math.sqrt(np[i]); nq[i] = Math.sqrt(nq[i]); }
        double mp = med(np), mq = med(nq); int R = 11; double[][] c = new double[2][2 * R + 1]; int used = 0;
        for (int i = 0; i < n; i++) {
            if (!(np[i] > 0) || !(nq[i] > 0) || np[i] > 3 * mp || nq[i] > 3 * mq) continue; used++;
            double e = (l.get(i)[3] - a0 - b1 * l.get(i)[2]) * FS; double[] x = rp[(int) l.get(i)[0]], y = rq[(int) l.get(i)[1]];
            for (int s = -R; s <= R; s++) { double v = 0; for (int k = s0; k < s1; k++) { double z = k + s - e; int f = (int) Math.floor(z); if (f < 0 || f + 1 >= LEN) continue; double g = z - f; v += x[k] * (y[f] * (1 - g) + y[f + 1] * g); } c[i % 2][s + R] += v / (np[i] * nq[i]); }
        }
        if (used < MIN_BEATS) return null; double[] all = new double[2 * R + 1]; for (int i = 0; i < all.length; i++) all[i] = c[0][i] + c[1][i];
        double[] a = top(all), h0 = top(c[0]), h1 = top(c[1]); double mid = sx / n; return new double[] { -(a[0] - R) * 2, a[1] / used, Math.abs(h0[0] - h1[0]) * 2, off + a0 + b1 * mid, p.strapStart + mid };
    }
    private static double[][] rest(float[][] w) {
        double[][] r = new double[w.length][LEN]; double[] c = new double[w.length];
        for (int k = 0; k < LEN; k++) { for (int i = 0; i < c.length; i++) c[i] = w[i][k]; double m = med(c); for (int i = 0; i < c.length; i++) r[i][k] = w[i][k] - m; }
        for (int i = 0; i < r.length; i++) r[i] = LeadBeat.Bq.run(LeadBeat.Bq.hp(4.0), r[i]); return r;
    }
    /** { place of the largest |value| (parabola), the value }. */
    private static double[] top(double[] c) {
        int b = 1; for (int i = 1; i < c.length - 1; i++) if (Math.abs(c[i]) > Math.abs(c[b])) b = i;
        double l = Math.abs(c[b - 1]), m = Math.abs(c[b]), r = Math.abs(c[b + 1]), d = l - 2 * m + r; return new double[] { b + (d < 0 ? Math.max(-0.5, Math.min(0.5, 0.5 * (l - r) / d)) : 0), c[b] };
    }
    /** The noise lag when it can be trusted, else NaN. want = shared(). */
    static double trusted(double[] g, int want) { return g == null || want == 0 || g[1] * want < NOISE_R || g[2] > HALVES_MS || Math.abs(g[0]) > 20 ? Double.NaN : g[0]; }
    /** The middle of the main beat (weighted by size, 60 ms each way), ms from the mark. */
    static double middle(double[] y) { double s = 0, t = 0; for (int i = PRE - 30; i <= PRE + 30; i++) { double w = Math.abs(y[i]); s += w; t += w * (i - PRE); } return s > 0 ? t / s * 1000 / FS : 0; }
    /** The same lead twice: { ms to add to b, r, size of b against a } over 120 ms before to 300 ms after the spike. */
    static double[] tie(double[] a, double[] b) { return tie(a, b, 24); }
    static double[] tie(double[] a, double[] b, double reach) {
        double[] best = { 0, -2, Double.NaN };
        for (int pass = 0; pass < 2; pass++) { double c = best[0], span = pass == 0 ? reach : 2, step = pass == 0 ? 2 : 0.25;
            for (double s = c - span; s <= c + span + 1e-9; s += step) { double[] y = SixLead.place(b, PRE, s, PRE, LEN); double[] q = alike(a, y); if (q[0] > best[1]) best = new double[] { s, q[0], q[1] }; } }
        return best;
    }
    private static double[] alike(double[] a, double[] b) {
        int lo = PRE - 60, hi = PRE + 150, n = hi - lo; double ma = 0, mb = 0; for (int i = lo; i < hi; i++) { ma += a[i] / n; mb += b[i] / n; }
        double ab = 0, aa = 0, bb = 0; for (int i = lo; i < hi; i++) { ab += (a[i] - ma) * (b[i] - mb); aa += (a[i] - ma) * (a[i] - ma); bb += (b[i] - mb) * (b[i] - mb); }
        return new double[] { aa > 0 && bb > 0 ? ab / Math.sqrt(aa * bb) : 0, aa > 0 ? ab / aa : Double.NaN };
    }

    // ------------------------------------------------------------------ a run, a session
    /** One run from its packets, its straps on one time base (the first of I, or the lead given). */
    static Run run(List<LeadPacket> ps) {
        Run r = new Run(); for (LeadPacket p : ps) { Sig s = sig(p); if (s != null && r.get(s.name) == null) r.s.add(s); r.key = p.key(); r.code = p.run; r.ms = Math.max(r.ms, p.triAt > 0L ? p.triAt : p.startMs); }
        if (r.s.isEmpty()) return r; Sig z = r.get("I"); if (z == null) for (Sig s : r.s) if (z == null || LEWIS.equals(z.name)) z = s;
        for (Sig s : r.s) if (s != z) {
            double t = trusted(noiseLag(z.p, s.p), shared(z.name, s.name));
            if (Double.isNaN(t)) { t = Math.max(-40, Math.min(40, middle(z.y) - middle(s.y))); s.assumed = true; }
            s.shiftMs = t; s.y = SixLead.place(s.y, PRE, t, PRE, LEN); level(s.y); }
        return r;
    }
    private static void move(Run r, double ms) { r.tieMs += ms; for (Sig s : r.s) { s.y = SixLead.place(s.y, PRE, ms, PRE, LEN); level(s.y); } }

    /** The newest session that gives leads I and III and at least one chest lead; an empty result when there is none. skip = keys that do not belong in it (breath held, sitting up). */
    static Result of(List<LeadPacket> all, java.util.Set<String> skip) { return of(all, skip, null); }
    static Result of(List<LeadPacket> all, java.util.Set<String> skip, Map<Long, String[]> plans) { Result c = clips(all, plans), l = list(all, skip); if (!c.ok() && !c.notes.isEmpty() && !l.ok()) return c; return c.ok() && (!l.ok() || c.toMs >= l.toMs) ? c : l; }
    static Result list(List<LeadPacket> all, java.util.Set<String> skip) {
        Map<String, List<LeadPacket>> by = new HashMap<>(); if (all != null) for (LeadPacket p : all) if (p != null && LeadPads.chest(p.run) && !LeadClip.is(p.run) && (skip == null || !skip.contains(p.key()))) { List<LeadPacket> l = by.get(p.key()); if (l == null) { l = new ArrayList<>(); by.put(p.key(), l); } l.add(p); }
        List<List<LeadPacket>> g = new ArrayList<>(by.values()); final Map<List<LeadPacket>, Long> at = new java.util.IdentityHashMap<>(); for (List<LeadPacket> l : g) { long t = 0; for (LeadPacket p : l) t = Math.max(t, p.triAt > 0L ? p.triAt : p.startMs); at.put(l, t); }
        Collections.sort(g, new java.util.Comparator<List<LeadPacket>>() { @Override public int compare(List<LeadPacket> a, List<LeadPacket> b) { return Long.compare(at.get(b), at.get(a)); } });
        for (int i = 0; i < g.size(); ) {
            int k = i; while (k + 1 < g.size() && at.get(g.get(k)) - at.get(g.get(k + 1)) <= GAP_MS && at.get(g.get(i)) - at.get(g.get(k + 1)) <= SPAN_MS) k++;
            List<Run> rs = new ArrayList<>(); for (int j = k; j >= i; j--) rs.add(run(g.get(j)));
            Result r = join(rs); if (r.ok()) return r; i = k + 1;
        }
        return new Result();
    }

    static Result join(List<Run> rs) {
        Result o = new Result(); Run base = null; for (Run r : rs) if (base == null && r.limb()) base = r; if (base == null) return o;
        base.tied = true; List<Run> in = new ArrayList<>(); in.add(base);
        while (true) {      // the best tie first; a run that shares no lead with the others comes last
            Run best = null; double[] bt = null;
            for (Run r : rs) if (!r.tied && !r.s.isEmpty()) for (Sig s : r.s) if (!LEWIS.equals(s.name)) for (Run q : in) { Sig a = q.get(s.name); if (a == null) continue; double[] t = tie(a.y, s.y); if (t[1] >= TIE_R && (bt == null || t[1] > bt[1])) { bt = t; best = r; } }
            if (best == null) break; move(best, bt[0]); best.tied = true; in.add(best);
        }
        double[] i0 = base.get("I").y; for (Run r : rs) if (!r.tied && !r.s.isEmpty()) { Sig s = r.s.get(0); for (Sig x : r.s) if (LEWIS.equals(s.name)) s = x; move(r, Math.max(-40, Math.min(40, middle(i0) - middle(s.y)))); r.tied = r.assumed = true; in.add(r); }
        // leads I and III of the session
        List<Sig> one = new ArrayList<>(), three = new ArrayList<>(); for (Run r : rs) if (r.limb()) { one.add(r.get("I")); three.add(r.get("III")); }
        double[] I = mean(one), T = mean(three); o.end = LEN; for (Run r : rs) { if (r.s.isEmpty()) continue; o.runs++; o.codes.add(r.code); o.fromMs = o.fromMs == 0L ? r.ms : Math.min(o.fromMs, r.ms); o.toMs = Math.max(o.toMs, r.ms); for (Sig s : r.s) { o.end = Math.min(o.end, s.end - 8); if (s.p.hr > 0) { o.hrLo = Math.min(o.hrLo, s.p.hr); o.hrHi = Math.max(o.hrHi, s.p.hr); } } }
        double ni = noise(one), nt = noise(three); int bi = beats(one), bt = beats(three); boolean as = any(three);
        double[] w = new double[LEN]; put(o, "I", I, true, false, bi, one.size(), ni);
        for (int k = 0; k < LEN; k++) w[k] = I[k] + T[k]; put(o, "II", w, false, as, Math.min(bi, bt), one.size(), Math.hypot(ni, nt)); put(o, "III", T, true, as, bt, three.size(), nt);
        for (int k = 0; k < LEN; k++) w[k] = -(2 * I[k] + T[k]) / 2; put(o, "aVR", w, false, as, Math.min(bi, bt), one.size(), Math.hypot(ni, nt / 2));
        for (int k = 0; k < LEN; k++) w[k] = (I[k] - T[k]) / 2; put(o, "aVL", w, false, as, Math.min(bi, bt), one.size(), Math.hypot(ni, nt) / 2);
        for (int k = 0; k < LEN; k++) w[k] = T[k] + I[k] / 2; put(o, "aVF", w, false, as, Math.min(bi, bt), one.size(), Math.hypot(ni / 2, nt));
        boolean far = false;
        for (String v : CHEST) {
            double[] sum = new double[LEN]; double sw = 0, ns = 0; int n = 0, b = 0; boolean a = false;
            for (Run r : rs) { Sig s = r.get(v); if (s == null) continue; boolean own = r.limb(); double[] i1 = own ? r.get("I").y : I, t1 = own ? r.get("III").y : T; double wt = s.p.beatS.length;
                if (!own) { long near = Long.MAX_VALUE; for (Run q : rs) if (q.limb()) near = Math.min(near, Math.abs(q.ms - r.ms)); if (near > FAR_MS) far = true; }
                for (int k = 0; k < LEN; k++) sum[k] += wt * (s.y[k] - (2 * i1[k] + t1[k]) / 3); sw += wt; ns += wt * wt * s.noise * s.noise; n++; b += s.p.beatS.length; a |= s.assumed || r.assumed; }
            if (n == 0) continue; for (int k = 0; k < LEN; k++) sum[k] /= sw; level(sum); put(o, v, sum, true, a, b, n, Math.sqrt(ns / (sw * sw) + sq(2 * ni / 3) + sq(nt / 3)));
        }
        List<Sig> lw = new ArrayList<>(); for (Run r : rs) if (r.get(LEWIS) != null) lw.add(r.get(LEWIS)); if (!lw.isEmpty()) put(o, LEWIS, mean(lw), true, false, beats(lw), lw.size(), noise(lw));
        // what two runs both hold
        for (String n : new String[] { "I", "III", "V1", "V2", "V3", "V4", "V5", "V6", LEWIS }) { Run f = null; Sig fs = null; for (Run r : rs) { Sig s = r.get(n); if (s == null) continue; if (fs != null) { Again g = new Again(); double[] t = tie(fs.y, s.y); g.name = n; g.r = t[1]; g.size = t[2]; g.minutes = (r.ms - f.ms) / 60000.0; g.sameSpot = fs.letter.equals(s.letter) && rs.indexOf(r) == rs.indexOf(f) + 1; o.again.add(g); } f = r; fs = s; } }
        if (far) o.notes.add("Some chest runs came more than 30 minutes after the arm and leg run.");
        end(o); StringBuilder q = new StringBuilder(); for (Lead l : o.leads.values()) if (l.measured && l.assumed) q.append(q.length() == 0 ? "" : ", ").append(l.name);
        if (q.length() > 0) o.notes.add("Lined up by the middle of the main beat, so up to 0.01 s early or late: " + q + ".");
        return o;
    }
    // ------------------------------------------------------------------ the guided recordings (LeadClip)
    /** One place of a recording: the straps' beats on one time base (b null on the arm pad). own = own clip. */
    private static final class Spot { String name = "", tag = ""; boolean own; LeadPacket pa, pb, pc; double[] a, b, c; double lb, lc; double[] gb, gc; double na, nb, nc; int beats; double hr; }
    private static final class Part { boolean ab, ac, wrongPad; double sizeB = 1, sizeC = 1, agree = 1, copy; double[] fb = { 1, 0, 1 }, fc = { 1, 0, 1 }; int chest; boolean own; long ms; final List<Spot> l = new ArrayList<>(); final java.util.TreeSet<String> lost = new java.util.TreeSet<>(); int heardA, heardB, heardC; }

    static volatile Map<Long, String[]> kept;      // the places as called, set by LightMore.packets (the light pages have no Context)
    static Result clips(List<LeadPacket> all) { return clips(all, kept); }
    /** The newest guided recording and those of the three hours before it (missing places, or the whole again on the same pads). plans: shared start -> the places as they were called (null, or none kept = the usual order). */
    static Result clips(List<LeadPacket> all, Map<Long, String[]> plans) {
        java.util.TreeMap<Long, List<LeadPacket>> by = new java.util.TreeMap<>(Collections.reverseOrder()); if (all != null) for (LeadPacket p : all) if (p != null && LeadClip.part(p.run)) { List<LeadPacket> l = by.get(p.triAt); if (l == null) { l = new ArrayList<>(); by.put(p.triAt, l); } l.add(p); }
        List<Part> q = new ArrayList<>(); Result bad = null; for (Map.Entry<Long, List<LeadPacket>> e : by.entrySet()) {
            if (!q.isEmpty() && q.get(0).ms - e.getKey() > SPAN_MS) break; Part p; try { p = part(e.getValue(), plans == null ? null : plans.get(e.getKey())); } catch (RuntimeException x) { continue; } p.ms = e.getKey();
            boolean pads = false; for (Spot x : p.l) pads |= x.b != null; if (!pads || p.agree < REFUSE_R || p.copy >= TOUCH_NO || p.wrongPad) { if (bad == null && q.isEmpty()) bad = refuse(p); continue; } if (!q.isEmpty() && q.get(0).own != p.own) break; q.add(p); }
        if (q.isEmpty()) return bad == null ? new Result() : bad; Collections.reverse(q); Result o = pool(q); if (bad != null && !bad.notes.isEmpty()) { o.failed = true; o.notes.add(0, "The newest recording gave nothing. " + bad.notes.get(0) + " These 12 leads are from the one before it."); } return known(o, usualOne(all));
    }
    static final double KNOWN_R = 0.95, KNOWN_NO = 0.60;
    static final String SWAPPED = "Lead I does not look like your earlier lead I. Check the letters: A on YOUR LEFT wrist, B on YOUR RIGHT wrist, C on YOUR LEFT ankle, the arm pad on YOUR RIGHT forearm. If one was wrong, record again: I, II, III, aVR, aVL and aVF here are wrong.";
    /** Lead I of strap A's newest ordinary runs, averaged; null = under three of them. */
    static double[] usualOne(List<LeadPacket> all) {
        List<LeadPacket> l = new ArrayList<>(); if (all != null) for (LeadPacket p : all) if (p != null && "A".equals(p.letter) && !LeadClip.is(p.run) && "I".equals(SixLead.leadOf(p.role)) && p.beatS != null && p.beatS.length >= 40) l.add(p);
        Collections.sort(l, new java.util.Comparator<LeadPacket>() { @Override public int compare(LeadPacket a, LeadPacket b) { return Long.compare(b.startMs, a.startMs); } }); double[] first = null, sum = new double[LEN], z = { 0 }; int n = 0;
        for (LeadPacket p : l) { double[] y = flat(p, z); if (y == null) continue; if (first == null) first = y; else y = SixLead.place(y, PRE, tie(first, y, 70)[0], PRE, LEN); for (int k = 0; k < LEN; k++) sum[k] += y[k]; if (++n == 6) break; }
        if (n < 3) return null; for (int k = 0; k < LEN; k++) sum[k] /= n; level(sum); return sum;
    }
    /** Straps or arm pad on the wrong side: lead I is then another lead. Under KNOWN_NO nothing is shown, under KNOWN_R a warning stands first. */
    static Result known(Result o, double[] usual) {
        Lead l = o.leads.get("I"); if (usual == null || l == null) return o; double[] y = new double[LEN]; for (int k = 0; k < LEN; k++) y[k] = l.uv[k]; double r = tie(usual, y, 70)[1]; o.checks.add(String.format(Locale.UK, "lead I against the usual r=%.3f", r));
        if (r < KNOWN_NO) { o.leads.clear(); o.notes.clear(); o.notes.add(SWAPPED.substring(0, SWAPPED.indexOf(" If one was"))+" No 12 leads are shown."); } else if (r < KNOWN_R) o.notes.add(0, SWAPPED); return o;
    }
    /** An earlier word than the newest recording's failure must not hide it: why it gave nothing. */
    private static Result refuse(Part p) { Result o = new Result(); o.agree = p.agree; o.sizeB = p.sizeB; o.sizeC = p.sizeC; for (Spot s : p.l) o.checks.add(s.name + " beats=" + s.beats + String.format(Locale.UK, " lagB=%.1f lagC=%.1f", s.lb, s.lc)); if (p.copy >= TOUCH_NO) o.notes.add(TOUCH_REFUSED); else if (p.wrongPad) o.notes.add(WRONG_PAD); else if (p.agree < REFUSE_R) o.notes.add(REFUSED); else o.notes.add(p.heardA == 0 || p.heardB < 2 || p.heardC == 0 ? "The last recording lacks strap " + (p.heardA == 0 ? "A" : p.heardB < 2 ? "B" : "C") + ": no place can be worked out." : "No place of the last recording had all three straps long enough."); return o; }

    static double[] wide(float[] v) { double[] d = new double[v.length]; for (int i = 0; i < d.length; i++) d[i] = v[i]; return d; }
    private static double first(LeadPacket p) { return p.strapStart + p.beatS[0]; } private static double last(LeadPacket p) { return p.strapStart + p.beatS[p.beatS.length - 1]; }
    /** The packet of these that covers p's stretch: the most seconds in common, 60 % of the shorter one or more (the straps' clocks stand within a second or two of each other, the places are a minute long). */
    private static LeadPacket mate(LeadPacket p, List<LeadPacket> l) {
        LeadPacket best = null; double most = 0; for (LeadPacket q : l) { double from = Math.max(first(p), first(q)), to = Math.min(last(p), last(q)); if (to - from > most && to - from >= 0.6 * Math.min(last(p) - first(p), last(q) - first(q))) { most = to - from; best = q; } } return best;
    }
    /** One recording: its places, each strap in time and size with A. */
    private static Part part(List<LeadPacket> ps, String[] plan) {
        Part r = new Part(); List<LeadPacket> A = new ArrayList<>(), B = new ArrayList<>(), C = new ArrayList<>(); LeadPacket flat = null; String run = ps.get(0).run; r.own = LeadClip.own(run); if (plan == null) plan = LeadClip.places(run);
        for (LeadPacket p : ps) { if ("B".equals(p.letter) && p.trace() != null) flat = p; if (p.beatS == null || p.beatS.length < MIN_BEATS) continue; if ("A".equals(p.letter)) A.add(p); else if ("B".equals(p.letter)) B.add(p); else if ("C".equals(p.letter)) C.add(p); }
        r.heardA = A.size(); r.heardB = B.size() + (flat == null ? 0 : 1); r.heardC = C.size(); List<LeadPacket> lead = r.own ? B : A; Collections.sort(lead, new java.util.Comparator<LeadPacket>() { @Override public int compare(LeadPacket x, LeadPacket y) { return Double.compare(x.strapStart, y.strapStart); } });
        for (LeadPacket p : lead) {
            String n = r.own ? LeadClip.placeAt((p.startMs - p.triAt) / 1000.0, plan) : LeadClip.placeOfRole(p.role); boolean arm = LeadClip.ARM.equals(n); if (n.isEmpty() || n.equals("V")) continue; Spot s = new Spot(); s.name = n; s.own = r.own;
            s.pa = r.own ? mate(p, A) : p; s.pb = r.own ? p : arm ? null : mate(p, B); s.pc = mate(p, C); if (s.pa == null || s.pc == null || !arm && s.pb == null) { r.lost.add(n); continue; }
            double[] z = { 0 }; s.a = flat(s.pa, z); s.na = z[0]; s.c = flat(s.pc, z); s.nc = z[0]; if (!arm) { s.b = flat(s.pb, z); s.nb = z[0]; } if (s.a == null || s.c == null || !arm && s.b == null) { r.lost.add(n); continue; }
            s.beats = Math.min(s.pa.beatS.length, Math.min(s.pc.beatS.length, arm ? 9999 : s.pb.beatS.length)); s.hr = s.pa.hr; r.l.add(s); if (arm && flat != null) { double k = LeadClip.copyIn(p, flat); if (!Double.isNaN(k)) r.copy = Math.max(r.copy, k); }
        }
        if (r.l.isEmpty()) return r; List<Spot> l = r.l;
        // time: one straight line a strap through every place; the clocks first, from all places together
        double kb = clock(l, false), kc = clock(l, true); for (Spot s : l) { s.gc = noiseLag(s.pa, s.pc, near(s.pa, s.pc, kc)); s.gb = s.pb == null ? null : noiseLag(s.pa, s.pb, near(s.pa, s.pb, kb)); }
        r.ab = line(l, false, r.own ? -1 : 1); r.ac = line(l, true, r.own ? -1 : 1); for (Spot s : l) { if (s.b != null) { s.b = SixLead.place(s.b, PRE, s.lb, PRE, LEN); level(s.b); } s.c = SixLead.place(s.c, PRE, s.lc, PRE, LEN); level(s.c); }
        if (r.own) { List<Double> g = new ArrayList<>(); for (Spot s : l) if (s.gc != null) g.add(s.gc[1]); r.wrongPad = g.size() >= 2 && med(box(g)) > 2 * NOISE_R; return r; }      // own clip: A and C share the LEFT arm, their noise must be opposite; the same way up = C's lead is on the right forearm too
        // size and the last fraction of a millisecond, from the steps between the pads (the same signal in all three straps)
        { Spot b0 = l.get(0); for (Spot x : l) if (ARM(x)) { b0 = x; break; } double[] i0 = one(b0); for (Spot x : l) if (x != b0) shift(x, tie(i0, one(x), 70)[0]); }      // first the places on one time base (by lead I, nearly right before the sizes are known): only then do the arms and the leg cancel in the steps
        for (Spot x : l) if (x.b != null) r.chest++; r.fb = fit(l, false); r.fc = fit(l, true); r.agree = r.chest < 5 ? 1 : Math.min(r.fb[2], r.fc[2]);
        return r;
    }
    /** Straps B and C brought to A's size. A short recording (under five chest places) takes the sizes of the session's long one: too few steps to measure them well; without one they stay within 5 %. */
    private static void size(Part p, Part big) {
        if (p.own) return; if (p.chest < 5) { if (big != null && big != p && big.chest >= 5) { p.fb = new double[] { big.fb[0], 0, p.fb[2] }; p.fc = new double[] { big.fc[0], 0, p.fc[2] }; } else { p.fb[0] = Math.max(0.95, Math.min(1.05, p.fb[0])); p.fc[0] = Math.max(0.95, Math.min(1.05, p.fc[0])); } } p.sizeB = p.fb[0]; p.sizeC = p.fc[0];
        for (Spot s : p.l) { if (s.b != null) { s.b = SixLead.place(s.b, PRE, p.fb[1], PRE, LEN); for (int k = 0; k < LEN; k++) s.b[k] *= p.fb[0]; } s.c = SixLead.place(s.c, PRE, p.fc[1], PRE, LEN); for (int k = 0; k < LEN; k++) s.c[k] *= p.fc[0]; }
    }
    private static void shift(Spot s, double t) { s.a = SixLead.place(s.a, PRE, t, PRE, LEN); level(s.a); if (s.b != null) { s.b = SixLead.place(s.b, PRE, t, PRE, LEN); level(s.b); } s.c = SixLead.place(s.c, PRE, t, PRE, LEN); level(s.c); }
    /** Lead I and lead II of one place. */
    private static double[] one(Spot s) { double[] y = new double[LEN]; for (int k = 0; k < LEN; k++) y[k] = s.a[k] - (s.own || s.b == null ? 0 : s.b[k]); return y; }
    private static double[] two(Spot s) { double[] y = new double[LEN]; for (int k = 0; k < LEN; k++) y[k] = s.own ? s.a[k] + s.c[k] : s.c[k] - (s.b == null ? 0 : s.b[k]); return y; }
    /** The pad's own voltage against Wilson's middle. */
    private static double[] pad(Spot s) { double[] y = new double[LEN]; for (int k = 0; k < LEN; k++) y[k] = s.own ? -s.b[k] - (2 * s.a[k] + s.c[k]) / 3 : -(s.a[k] + s.b[k] + s.c[k]) / 3; level(y); return y; }
    private static double padNoise(Spot s) { return s.own ? Math.sqrt(sq(s.nb) + sq(2 * s.na / 3) + sq(s.nc / 3)) : Math.sqrt(sq(s.na) + sq(s.nb) + sq(s.nc)) / 3; }

    private static Result pool(List<Part> q) {
        Result o = new Result(); List<Spot> l = new ArrayList<>(); boolean as = false, touch = false; Part big = null; for (Part p : q) if (big == null || p.chest > big.chest) big = p; for (Part p : q) size(p, big); for (int i = 0; i < q.size(); i++) { Part p = q.get(i); for (Spot s : p.l) { s.tag = String.valueOf(i); l.add(s); } as |= !p.ab || !p.ac; touch |= p.copy >= LeadClip.FLAT; o.lost.addAll(p.lost); }
        Part z = big; o.own = z.own; o.sizeB = z.sizeB; o.sizeC = z.sizeC; o.agree = 1; for (Part p : q) o.agree = Math.min(o.agree, p.agree); o.runs = q.size(); o.fromMs = q.get(0).ms; o.toMs = q.get(q.size() - 1).ms; o.codes.add(z.own ? LeadClip.OWN : LeadClip.ONE); o.end = LEN;
        // the places on one time base by lead I; the arm pad (own clip: every place) reads it directly
        Spot base = l.get(0); for (Spot s : l) if (ARM(s)) { base = s; break; } double[] i0 = one(base); boolean[] in = new boolean[l.size()]; for (int i = 0; i < in.length; i++) in[i] = true;
        for (Spot s : l) { o.end = Math.min(o.end, endFor(s.hr) - 8); o.hrLo = Math.min(o.hrLo, s.hr); o.hrHi = Math.max(o.hrHi, s.hr); if (s == base) continue; double t = tie(i0, one(s), 70)[0]; shift(s, t); }
        double[] I = null, T = null; double ni = 0, nt = 0; int bi = 0;
        for (int pass = 0; pass < 2; pass++) {      // the session's lead I, then the places that do not match it go
            I = new double[LEN]; T = new double[LEN]; double w0 = 0, nv = 0, nu = 0; bi = 0;
            for (int i = 0; i < l.size(); i++) { if (!in[i]) continue; Spot s = l.get(i); double w = s.beats * (ARM(s) ? 8 : 1); double[] y = one(s), x = two(s); for (int k = 0; k < LEN; k++) { I[k] += w * y[k]; T[k] += w * x[k]; } w0 += w; bi += s.beats; double b = s.own || s.b == null ? 0 : sq(s.nb); nv += w * w * (sq(s.na) + b); nu += w * w * (s.own ? sq(s.na) + sq(s.nc) : sq(s.nc) + b); }
            if (!(w0 > 0)) return refused(o); for (int k = 0; k < LEN; k++) { I[k] /= w0; T[k] /= w0; } level(I); level(T); ni = Math.sqrt(nv) / w0; nt = Math.sqrt(nu) / w0; if (pass == 1) break;
            // every place's lead I against the first place's; the middle size of a recording is the measure, so one odd place (the arm pad too) can not throw out the others
            double[][] m = new double[l.size()][]; for (int i = 0; i < m.length; i++) m[i] = tie(i0, one(l.get(i))); for (int c = 0; c < q.size(); c++) { List<Double> z1 = new ArrayList<>(); for (int i = 0; i < m.length; i++) if (l.get(i).tag.equals(String.valueOf(c)) && m[i][1] >= SHOW_R) z1.add(m[i][2]); double mid = z1.isEmpty() ? 1 : med(box(z1));
                for (int i = 0; i < m.length; i++) { Spot s = l.get(i); if (!s.tag.equals(String.valueOf(c))) continue; o.checks.add(String.format(Locale.UK, "%s r=%.3f size=%.2f beats=%d", s.name, m[i][1], m[i][2] / mid, s.beats)); if (m[i][1] < SHOW_R || Math.abs(m[i][2] / mid - 1) > SHOW_SIZE) { in[i] = false; if (ARM(s)) o.notes.add("Lead I changed after the first minute: the arm pad's own beat is left out."); else o.lost.add(s.name); } } }
        }
        Map<String, double[]> got = new LinkedHashMap<>(); Map<String, Integer> gb = new HashMap<>(); Map<String, Double> gn = new HashMap<>(); Map<String, Integer> gr = new HashMap<>();
        for (String v : new String[] { "V1", "V2", "V3", "V4", "V5", "V6", LeadClip.TOP }) {
            double[] sum = new double[LEN]; double sw = 0, ns = 0; int b = 0, n = 0; Spot f = null; for (int i = 0; i < l.size(); i++) { Spot s = l.get(i); if (!in[i] || !s.name.equals(v)) continue; double[] y = pad(s); if (f != null) { double[] t = tie(pad(f), y); Again g = new Again(); g.name = v; g.r = t[1]; g.size = t[2]; g.minutes = Math.abs(s.pa.strapStart - f.pa.strapStart) / 60; g.sameSpot = true; o.again.add(g); } else f = s; double w = s.beats; for (int k = 0; k < LEN; k++) sum[k] += w * y[k]; sw += w; ns += w * w * sq(padNoise(s)); b += s.beats; n++; }
            if (sw == 0) continue; for (int k = 0; k < LEN; k++) sum[k] /= sw; level(sum); got.put(v, sum); gb.put(v, b); gn.put(v, Math.sqrt(ns) / sw); gr.put(v, n); o.lost.remove(v); o.places++;
        }
        int chest = 0; for (String v : got.keySet()) if (v.startsWith("V")) chest++; if (chest == 0) return refused(o); for (int i = 0; i < l.size(); i++) if (in[i] && ARM(l.get(i))) { o.places++; o.lost.remove(LeadClip.ARM); break; }
        double[] w = new double[LEN]; put(o, "I", I, true, as, bi, 1, ni); put(o, "II", T, !z.own, as, bi, 1, nt); for (int k = 0; k < LEN; k++) w[k] = T[k] - I[k]; put(o, "III", w, true, as, bi, 1, nt);
        for (int k = 0; k < LEN; k++) w[k] = -(I[k] + T[k]) / 2; put(o, "aVR", w, false, as, bi, 1, Math.hypot(ni, nt) / 2); for (int k = 0; k < LEN; k++) w[k] = I[k] - T[k] / 2; put(o, "aVL", w, false, as, bi, 1, Math.hypot(ni, nt / 2)); for (int k = 0; k < LEN; k++) w[k] = T[k] - I[k] / 2; put(o, "aVF", w, false, as, bi, 1, Math.hypot(ni / 2, nt));
        for (String v : CHEST) if (got.containsKey(v)) put(o, v, got.get(v), true, as, gb.get(v), gr.get(v), gn.get(v));
        double[] v1 = got.get("V1"), top = got.get(LeadClip.TOP); o.top = top != null; if (v1 != null && top != null) { for (int k = 0; k < LEN; k++) w[k] = v1[k] - top[k]; put(o, LEWIS, w, true, as, Math.min(gb.get("V1"), gb.get(LeadClip.TOP)), 1, Math.hypot(gn.get("V1"), gn.get(LeadClip.TOP))); }
        if (touch) o.notes.add(TOUCH); if (o.agree < AGREE_R) o.notes.add("The three straps agree less than they should. Look at the leads and the foil before you trust the small waves.");
        for (int i = 1; i <= 3; i++) if (same(got.get("V" + i), got.get("V" + (i + 1)))) o.notes.add("V" + (i + 1) + " looks like V" + i + ": was the clip on the right pad?");
        if (got.containsKey("V2") && got.containsKey("V4") && up(got.get("V4")) < up(got.get("V2"))) o.notes.add("The upward beat is smaller in V4 than in V2: were the pads in their places, and the clip on the right one?");
        for (Again g : o.again) if (g.name.equals("V2") && g.r < REPEAT_R) { o.notes.add("V2 did not repeat well: the beat or the contact changed during the recording. Record it again on the same pads."); break; }
        o.lost.remove(LeadClip.ARM.equals(base.name) ? LeadClip.ARM : ""); if (!o.lost.isEmpty()) { StringBuilder b = new StringBuilder(); for (String n : o.lost) b.append(b.length() == 0 ? "" : ", ").append(LeadClip.place(n)); o.notes.add("Left out, too short or not matching the rest: " + b + "."); }
        end(o); if (as) o.notes.add("The straps were laid on each other by the main beat, so a lead can be up to 0.01 s early or late."); return o;
    }
    static final double SAME_UV = 60;
    /** The same pad twice: nowhere more than SAME_UV apart from 120 ms before the spike to 300 ms after it. A question on the page, never a refusal. */
    static boolean same(double[] a, double[] b) { if (a == null || b == null) return false; for (int k = PRE - 60; k < PRE + 150; k++) if (Math.abs(a[k] - b[k]) >= SAME_UV) return false; return true; }
    static double up(double[] y) { double m = 0; for (int k = PRE - 30; k <= PRE + 30; k++) m = Math.max(m, y[k]); return m; }
    private static Result refused(Result o) { o.leads.clear(); o.notes.add(REFUSED); return o; }
    /** The chest places a session still lacks, in their order; empty = none, or nothing to go on with. */
    static List<String> open(Result r) { List<String> o = new ArrayList<>(); if (r == null || r.places == 0) return o; for (String v : CHEST) if (!r.leads.containsKey(v)) o.add(v); if (!r.top) o.add(LeadClip.TOP); return o; }

    /** How far strap B's (or C's) clock stands from A's, the middle of all places; NaN with none. */
    private static double clock(List<Spot> l, boolean c) { List<Double> d = new ArrayList<>(); for (Spot s : l) { LeadPacket q = c ? s.pc : s.pb; if (q == null) continue; double[] m = SixLead.matchClocks(s.pa.beatS, s.pa.strapStart, q.beatS, q.strapStart); if (m[0] >= MIN_BEATS) d.add(m[1] / 1000); } return d.isEmpty() ? Double.NaN : med(box(d)); }
    /** This place's own distance when it lies within 0.1 s of all places', else theirs. */
    private static double near(LeadPacket p, LeadPacket q, double all) { double[] m = SixLead.matchClocks(p.beatS, p.strapStart, q.beatS, q.strapStart); return m[0] >= MIN_BEATS && (Double.isNaN(all) || Math.abs(m[1] / 1000 - all) < 0.1) ? m[1] / 1000 : all; }
    private static boolean ARM(Spot s) { return LeadClip.ARM.equals(s.name); }
    /** A strap's averaged beat, its own high-pass undone, the level before the spike zero, its size untouched; noise[0] = the noise left in the average. */
    private static double[] flat(LeadPacket p, double[] noise) {
        if (p.avgUv == null || p.fs != FS || p.pre != PRE || p.avgUv.length != LEN) return null; int e = endFor(p.hr); double[] x = new double[e]; for (int i = 0; i < e; i++) { x[i] = p.avgUv[i]; if (Double.isNaN(x[i]) || Double.isInfinite(x[i])) return null; }
        double fc = EcgIntervals.STRAP_HP_FC_HZ; double[] u = fc > 0 ? EcgIntervals.undoHighPass(x, fc) : x, y = new double[LEN]; for (int i = 0; i < LEN; i++) y[i] = u[Math.min(i, e - 1)]; level(y); noise[0] = p.noiseUv * 1.25 / Math.sqrt(p.beatS.length); return y;
    }
    /** Each place's shift of strap B (or C): the clocks' distance is a straight line through the places whose noise can be trusted (want = the sign the shared noise must have); false = under three of them, the main beats are laid on each other. */
    private static boolean line(List<Spot> l, boolean c, int want) {
        List<double[]> q = new ArrayList<>(); for (Spot s : l) { double[] g = c ? s.gc : s.gb; if (g != null && !Double.isNaN(trusted(g, want))) q.add(new double[] { g[4], g[3] - g[0] / 1000 }); }
        boolean sure = q.size() >= 3; if (!sure) for (Spot s : l) { double[] g = c ? s.gc : s.gb, y = c ? s.c : s.b; if (g == null || y == null || !Double.isNaN(trusted(g, want))) continue; double[] t = s.own ? null : tie(s.a, y); if (t == null || t[1] >= 0.9) q.add(new double[] { g[4], g[3] - (t == null ? middle(s.a) - middle(y) : t[0]) / 1000 }); }
        if (q.isEmpty()) return false;
        double t0 = q.get(0)[0]; List<Double> sl = new ArrayList<>(); for (int i = 0; i < q.size(); i++) for (int k = 0; k < i; k++) if (Math.abs(q.get(i)[0] - q.get(k)[0]) > 60) sl.add((q.get(i)[1] - q.get(k)[1]) / (q.get(i)[0] - q.get(k)[0]));
        double b = sl.isEmpty() ? 0 : Math.max(-1e-4, Math.min(1e-4, med(box(sl)))); List<Double> in = new ArrayList<>(); for (double[] x : q) in.add(x[1] - b * (x[0] - t0)); double a = med(box(in));
        for (Spot s : l) { double[] g = c ? s.gc : s.gb, y = c ? s.c : s.b; if (y == null) continue; double t = g == null ? s.own ? middle(s.a) - middle(y) : tie(s.a, y)[0] : (g[3] - (a + b * (g[4] - t0))) * 1000; if (c) s.lc = t; else s.lb = t; } return sure;
    }
    private static double[] box(List<Double> l) { double[] d = new double[l.size()]; for (int i = 0; i < d.length; i++) d[i] = l.get(i); return d; }
    /** Strap B (or C) against A on the differences between chest places: { size to multiply it with, ms to move it, likeness }. Two places at least, else { 1, 0, 1 }. */
    private static double[] fit(List<Spot> l, boolean c) {
        double g = 1, t = 0, r = 1; List<Spot> v = new ArrayList<>(); for (Spot s : l) if (s.b != null) v.add(s); if (v.size() < 2) return new double[] { 1, 0, 1 }; int lo = PRE - 60, hi = PRE + 180;
        for (int pass = 0; pass < 3; pass++) {
            double xx = 0, xy = 0, yy = 0, dd = 0, de = 0; for (int i = 0; i < v.size(); i++) for (int j = 0; j < i; j++) { double[] a1 = v.get(i).a, a2 = v.get(j).a, b1 = c ? v.get(i).c : v.get(i).b, b2 = c ? v.get(j).c : v.get(j).b; double[] y = new double[LEN]; for (int k = 0; k < LEN; k++) y[k] = b1[k] - b2[k]; y = SixLead.place(y, PRE, t, PRE, LEN);
                double my = 0, ma = 0; for (int k = lo; k < hi; k++) { my += y[k] / (hi - lo); ma += (a1[k] - a2[k]) / (hi - lo); }
                for (int k = lo; k < hi; k++) { double a = a1[k] - a2[k] - ma, b = y[k] - my, d = (y[k + 1] - y[k - 1]) / 4; xx += b * b; xy += a * b; yy += a * a; dd += d * d; de += (a - g * b) * d; } }      // d = slope per ms
            if (!(xx > 0) || !(yy > 0) || !(dd > 0)) return new double[] { 1, 0, 0 }; g = xy / xx; r = xy / Math.sqrt(xx * yy); t = Math.max(-2, Math.min(2, t - de / dd / g));
        }
        return new double[] { g > 0.85 && g < 1.18 ? g : 1, t, g > 0.85 && g < 1.18 ? r : 0 };
    }
    /** The notes both kinds share. */
    private static void end(Result o) {
        for (Again g : o.again) if (g.r < TIE_R) o.notes.add("Lead " + g.name + " looks different the second time: a pad, the clip or your position may have changed.");
        if (o.hrHi > FAST) o.notes.add("Your heart rate was above 80: the level after the beat is less sure.");
        if (!o.missing().isEmpty()) o.notes.add("Not recorded: " + String.join(", ", o.missing()) + ". An empty box is never filled in.");
    }
    private static double sq(double x) { return x * x; }
    private static boolean any(List<Sig> l) { for (Sig s : l) if (s.assumed) return true; return false; }
    private static int beats(List<Sig> l) { int n = 0; for (Sig s : l) n += s.p.beatS.length; return n; }
    private static double noise(List<Sig> l) { double s = 0, w = 0; for (Sig x : l) { double b = x.p.beatS.length; s += b * b * x.noise * x.noise; w += b; } return w > 0 ? Math.sqrt(s) / w : Double.NaN; }
    private static double[] mean(List<Sig> l) { double[] o = new double[LEN]; double w = 0; for (Sig s : l) { double b = s.p.beatS.length; w += b; for (int k = 0; k < LEN; k++) o[k] += b * s.y[k]; } for (int k = 0; k < LEN; k++) o[k] /= w; return o; }
    private static void put(Result o, String n, double[] y, boolean measured, boolean assumed, int beats, int runs, double noise) { Lead l = new Lead(); l.name = n; l.uv = new float[LEN]; for (int i = 0; i < LEN; i++) l.uv[i] = (float) y[i]; l.measured = measured; l.assumed = assumed; l.beats = beats; l.runs = runs; l.noiseUv = noise; o.leads.put(n, l); }

    // ------------------------------------------------------------------ the page's words
    static String foot(Result r) { return (r.places > 0 ? "Made from one place after the other, not from one moment." : "Made from the runs of one session, not from one moment.") + " Pads placed by hand: 1 cm changes the picture. Not a medical recording. Not a diagnosis."; }
    static String sizes(Result r) { return r.own ? "Own clip: strap A on lead I, strap C on lead III, strap B on the chest pads." : String.format(Locale.UK, "Against strap A, strap B was multiplied by %.3f and strap C by %.3f. Likeness of the straps: %.3f (1 = the same).", r.sizeB, r.sizeC, r.agree); }
    static String head(Result r) { return !r.ok() ? "No 12-lead beat yet" : r.missing().isEmpty() ? "Your average beat in 12 leads" : "Your average beat in " + (6 + r.chest()) + " of 12 leads"; }
    static String sub(Result r, java.util.TimeZone tz) {
        if (!r.ok()) return "It comes after the guided recording of the gel-pad session, or after its chest runs.";
        java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("d MMMM yyyy, HH:mm", Locale.UK), h = new java.text.SimpleDateFormat("HH:mm", Locale.UK); f.setTimeZone(tz); h.setTimeZone(tz);
        return f.format(new java.util.Date(r.fromMs)) + (r.runs > 1 ? " to " + h.format(new java.util.Date(r.toMs)) : "") + ", " + (r.places > 0 ? r.places + " places" + (r.runs > 1 ? ", " + r.runs + " recordings" : "") : r.runs + (r.runs == 1 ? " run" : " runs")) + (r.hrHi > 0 ? String.format(Locale.UK, ", heart rate %.0f to %.0f", r.hrLo, r.hrHi) : "");
    }
    static final String MARKS = "Plain name: a strap was on it. Name with a star: worked out from other leads. One small square is 0.04 s across and 0.1 mV up, as on hospital paper.";
    /** "V1: 118 beats, noise 3 uV" rows of the page. */
    static List<String> rows(Result r) {
        List<String> o = new ArrayList<>(); for (String[] c : new String[][] { LIMB, CHEST, { LEWIS } }) for (String n : c) { Lead l = r.leads.get(n); if (l != null) o.add(n + (n.equals(LEWIS) ? " lead" : "") + "  \u00b7  " + (l.measured ? "measured" : "worked out") + "  \u00b7  " + l.beats + " beats" + (l.runs > 1 ? r.places > 0 ? ", " + l.runs + " times" : " in " + l.runs + " runs" : "") + (Double.isNaN(l.noiseUv) ? "" : String.format(Locale.UK, "  \u00b7  noise %.0f \u00b5V", Math.max(1, l.noiseUv)))); }
        return o;
    }
    static List<String> againRows(Result r) { List<String> o = new ArrayList<>(); for (Again a : r.again) if (a.r > -2) o.add(String.format(Locale.UK, "%s twice, %.0f min apart%s: %s (%.3f), size %.0f %%", a.name, a.minutes, a.sameSpot ? ", same pad" : "", a.r >= REPEAT_R ? "the same shape" : a.r >= SAME_R ? "nearly the same shape" : "a different shape", a.r, 100 * a.size)); return o; }

    /** The three cards: P wave, S dip, U wave: { title, line }. Each names the lead that shows it best. */
    static List<String[]> cards(Result r) {
        List<String[]> o = new ArrayList<>(); if (!r.ok()) return o; double hr = r.hrHi; String pn = "", sn = ""; LeadPads.Waves pw = null, sw = null, uw = null; String un = "";
        for (String n : new String[] { LEWIS, "V1", "II", "III", "aVF", "V2" }) { LeadPads.Waves w = wave(r, n, hr); if (w == null || Double.isNaN(w.ratio) || w.p < 5 * r.leads.get(n).noiseUv) continue; if (pw == null || w.ratio > pw.ratio) { pw = w; pn = n; } }
        for (String n : new String[] { "V1", "V2", "V3", "V4", "III" }) { LeadPads.Waves w = wave(r, n, hr); if (w != null && (sw == null || w.s < sw.s)) { sw = w; sn = n; } }
        for (String n : new String[] { "V2", "V3" }) { LeadPads.Waves w = wave(r, n, hr); if (w != null && w.u > 0 && w.u > 3 * r.leads.get(n).noiseUv && (uw == null || w.u > uw.u)) { uw = w; un = n; } }
        LeadPads.Waves two = wave(r, "II", hr);
        o.add(new String[] { "P wave", pw == null ? "Not clear in any lead of this session." : String.format(Locale.UK, "It stands out most in %s: %.0f \u00b5V, %.0f %% of the main beat%s.", say(pn), pw.p, 100 * pw.ratio, pn.equals("II") || two == null || !(two.ratio > 0) ? "" : String.format(Locale.UK, " (lead II: %.0f %%)", 100 * two.ratio)) });
        o.add(new String[] { "S dip", sw == null || sw.s > -30 ? "Almost none in these leads." : String.format(Locale.UK, "Deepest in %s: %.0f \u00b5V under the level before the beat.", say(sn), -sw.s) });
        o.add(new String[] { "U wave", hr > LeadPads.U_MAX_HR ? "Not judged: your heart rate was above 75." : !r.leads.containsKey("V2") && !r.leads.containsKey("V3") ? "Needs V2 or V3." : uw == null ? "Not seen in V2 or V3. It is small and often not there." : String.format(Locale.UK, "Possible in %s: %.0f \u00b5V, %.0f ms after the T wave. One average cannot prove it.", un, uw.u, uw.uMs) });
        return o;
    }
    private static String say(String n) { return n.equals(LEWIS) ? "the Lewis lead" : n.startsWith("V") ? n : "lead " + n; }
    static LeadPads.Waves wave(Result r, String n, double hr) { Lead l = r.leads.get(n); if (l == null) return null; LeadPads.Waves w = LeadPads.waves(Arrays.copyOf(l.uv, Math.max(r.end, PRE + 190)), PRE, hr); return w; }

    /** The chest light of the light pages: { float[] uV, Integer pre, Long ms }, or null. */
    static Object[] chest(Result r, String v) { Lead l = r == null ? null : r.leads.get(v); return l == null || !r.ok() ? null : new Object[] { l.uv, r.pre, r.toMs }; }
}
