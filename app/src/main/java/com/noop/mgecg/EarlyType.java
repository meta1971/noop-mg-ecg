package com.noop.mgecg;

// FILE VERSION 0.148.0 (21 Dec 2026): (J) NEW. EARLY BEATS checked and typed (agent ECTOPY options 1-5; a Java port of its feat.py / final_mg.py rule on the report's own strip). Pure Java (no
//   Android). Each beat RhythmRule's E1 flagged (timing only) is checked on the 500 Hz strip against the reading's average beat (median of >= 8 regular beats, -100..+120 ms around R):
//   (1) expected-beat check: a normal-size QRS (correlation > 0.6 with the average beat and > 0.6 of its height) sits where the beat was due (previous beat + L, +-80 ms, >= 120 ms from the
//   detected beats), or the two gaps add up to under 1.2 L (C < 0.6) -> 'not an early beat' (ECTOPY: 14 of 14 H10-proven strap artefacts, 0 of 7 real early beats; PhysioNet cost 1.3-7.5 % of
//   real PVCs, 0-5 % of PACs); (2) 'cannot tell' without an average beat of >= 8 regular beats, when the reading's median beat correlation is under 0.6 or the 4 + 4 neighbours' median QRS
//   correlation is under 0.90; (3) else 'likely from the lower chambers' if the QRS correlation is under 0.6 or the residual over 0.5, otherwise 'likely from the upper chambers' (INCART lead I
//   held out: upper Se 0.78-0.90 / PPV 0.73-0.93, lower Se 0.98-1.00 / PPV 0.98; his 7 two-lead-confirmed beats 7 of 7). A rate per minute over the reading's clean minutes with an exact Poisson
//   95 % range (never framed as risk or burden). The 'Early beats' rhythm word needs >= 2 checked (typed) beats (EcgReport.rhythmTile). 'Seen on 2 leads': a second lead's early beat within
//   40 ms (seenOn2Leads; the report gets a second lead's times only where one is passed in). Display only: Result.early, HRV and every stored night value are unchanged.
// FIX ROUND S7 (REVIEW148C SHOULD-7): the decision runs in final_mg.py's order ('cannot tell' checks first, then the expected-beat gate, then lower / upper; NaN neighbour value neutral; NaN L -> 'cannot tell'; decide()).
// FILE VERSION 0.150.0 (22 Dec 2026): (E2) 'likely from the upper chambers' only when the pause after the beat is incomplete (C < 0.97, ALGOECT option 2); a beat that matched the usual QRS with a full pause (C >= 0.97, or no pause measured) is 'early beat, type unclear' (UNCLEAR: still a checked early beat, so the count, the rate and the rhythm-word gate are unchanged).

import java.util.Arrays;
import java.util.Locale;

final class EarlyType {
    private EarlyType() {}

    static final int FS = 500;
    static final int UPPER = 1, LOWER = 2, NOT_EARLY = 3, CANNOT_TELL = 4;
    // 0.150.0 E2 begin
    /** 0.150.0 E2: an early beat that passed every check and matched the usual QRS, but with a full pause after it (C >= C_UPPER_MAX): the chamber is not stated. */
    static final int UNCLEAR = 5;
    /** 0.150.0 E2 (ALGOECT option 2): 'upper chambers' needs C = (pre + post) / 2L under this (a PAC usually resets the sinus node: an incomplete pause; a PVC usually does not).
     *  ALGOECT what-if (EC57, all 6 halves): true-S share of 'upper' calls MIT 0.61 -> 0.76 / 0.30 -> 0.36, INCART 0.84 -> 0.93 / 0.83 -> 0.90, SVDB 0.86 -> 0.92 / 0.69 -> 0.77, for 35-50 %
     *  fewer calls; true V called 'upper' 87 -> 22 (MIT), 29 -> 7 (INCART), 382 -> 124 (SVDB). ECTOPY's 6 H10-confirmed upper beats had C 0.87-0.93: they stay 'upper'. */
    static final double C_UPPER_MAX = 0.97;
    // 0.150.0 E2 end
    static final int Q0 = -50, Q1 = 60, LAG = 15, EB_LAG = 40, EB_AWAY = 60;      // samples: -100..+120 ms, +-30 ms, +-80 ms, 120 ms
    static final int MIN_TEMPLATE = 8;
    static final double CQ_LOWER = 0.6, RS_LOWER = 0.5, EB_CORR = 0.6, EB_AMP = 0.6, C_NOT_EARLY = 0.6, MEDIAN_CORR_MIN = 0.6, NEIGHBOUR_CORR_MIN = 0.90;
    static final double TWO_LEADS_S = 0.040;

    static final class Beat { double tS = Double.NaN, p = Double.NaN, c = Double.NaN, cq = Double.NaN, rs = Double.NaN, eb = Double.NaN, ebAm = Double.NaN; int type = CANNOT_TELL; String why = ""; boolean twoLeads; }
    static final class Result {
        Beat[] beats = new Beat[0];
        int flagged, upper, lower, notEarly, cannotTell, templateN, twoLeads;
        int unclear;      // 0.150.0 E2: early beats checked on the trace whose chamber is not stated (full pause)
        double cleanMin = Double.NaN, medianCorr = Double.NaN;
        // was: int checked() { return upper + lower; }      // 0.150.0 E2 (was)
        int checked() { return upper + lower + unclear; }      // 0.150.0 E2: a 'type unclear' beat passed every check, so it counts as before (as 'upper' did)
    }

    static String typeWord(int t) {
        // was: return t == UPPER ? "early beat, likely from the upper chambers" : t == LOWER ? "early beat, likely from the lower chambers" : t == NOT_EARLY ? "not an early beat" : "cannot tell";      // 0.150.0 E2 (was)
        return t == UPPER ? "early beat, likely from the upper chambers" : t == LOWER ? "early beat, likely from the lower chambers" : t == UNCLEAR ? "early beat, type unclear" : t == NOT_EARLY ? "not an early beat" : "cannot tell";      // 0.150.0 E2
    }

    /** The check on a reading: mv = the strip's display trace (mV, 500 Hz, NaN = no signal), rrMs / rrTimeS = the analyser's intervals and their end times (s on the strip clock),
     *  early = E1 flag per interval (the beat at its end), usableS = the reading's clean seconds. Never throws; null on no input. */
    static Result check(double[] mv, double[] rrMs, double[] rrTimeS, boolean[] early, double usableS) {
        try { return check0(mv, rrMs, rrTimeS, early, usableS); } catch (Throwable e) { return null; }      // FIX ROUND NIT-8 (REVIEW148C): Throwable, as PubSqi.of
    }

    private static Result check0(double[] y, double[] rrMs, double[] rrTimeS, boolean[] early, double usableS) {
        if (y == null || rrMs == null || rrTimeS == null || early == null) return null;
        int n = Math.min(rrMs.length, Math.min(rrTimeS.length, early.length));
        Result R = new Result(); R.cleanMin = usableS > 0 ? usableS / 60.0 : Double.NaN;
        int[] b = NnFilter.boundsFromTimes(Arrays.copyOf(rrMs, n), Arrays.copyOf(rrTimeS, n));
        // beats: per interval i, the beat at its end (pos), with pre = rr[i], post = rr[i+1] in the run, L = RhythmRule's centred median
        int[] pos = new int[n]; double[] pre = new double[n], post = new double[n], L = new double[n];
        Arrays.fill(post, Double.NaN); Arrays.fill(L, Double.NaN);
        double[] buf = new double[2 * RhythmRule.EARLY_REF_SIDE];
        for (int r = 0; r + 1 < b.length; r++) {
            int from = b[r], to = b[r + 1];
            for (int i = from; i < to; i++) {
                pos[i] = (int) Math.round(rrTimeS[i] * FS); pre[i] = rrMs[i];
                if (i + 1 < to) post[i] = rrMs[i + 1];
                int c = 0;
                for (int q = Math.max(from, i - RhythmRule.EARLY_REF_SIDE); q < i; q++) buf[c++] = rrMs[q];
                for (int q = i + 2; q < Math.min(to, i + 2 + RhythmRule.EARLY_REF_SIDE); q++) buf[c++] = rrMs[q];
                if (c >= RhythmRule.EARLY_MIN_REF) L[i] = NnFilter.median(buf, c);
            }
        }
        // the average beat: median over regular beats (|P - 1| < 0.1 and |Q - 1| < 0.1) whose window has signal
        int w = Q1 - Q0; double[][] win = new double[n][]; boolean[] reg = new boolean[n]; int nreg = 0;
        for (int i = 0; i < n; i++) {
            win[i] = window(y, pos[i], Q0 - LAG, Q1 + LAG);
            double P = pre[i] / L[i], Q = post[i] / L[i];
            reg[i] = win[i] != null && !Double.isNaN(L[i]) && Math.abs(P - 1) < 0.1 && Math.abs(Q - 1) < 0.1 && !early[i];
            if (reg[i]) nreg++;
        }
        R.templateN = nreg;
        double[] T = null;
        if (nreg >= MIN_TEMPLATE) {
            T = new double[w]; double[] col = new double[nreg];
            for (int j = 0; j < w; j++) { int g = 0; for (int i = 0; i < n; i++) if (reg[i]) col[g++] = win[i][LAG + j]; Arrays.sort(col, 0, g); T[j] = g % 2 == 1 ? col[g / 2] : (col[g / 2 - 1] + col[g / 2]) / 2.0; }
        }
        // QRS correlation of every beat with the average beat (best lag +-30 ms)
        double[] cq = new double[n], rs = new double[n]; Arrays.fill(cq, Double.NaN); Arrays.fill(rs, Double.NaN);
        if (T != null) for (int i = 0; i < n; i++) if (win[i] != null) {
            double best = -2; int bl = 0;
            for (int lg = -LAG; lg <= LAG; lg++) { double c = corr(win[i], LAG + lg, T); if (c > best) { best = c; bl = lg; } }
            cq[i] = best; rs[i] = resid(win[i], LAG + bl, T);
        }
        double[] rc = new double[n]; int k = 0; for (int i = 0; i < n; i++) if (reg[i] && !Double.isNaN(cq[i])) rc[k++] = cq[i];
        R.medianCorr = k > 0 ? NnFilter.median(rc, k) : Double.NaN;
        double tpp = T == null ? Double.NaN : ptp(T, 0, T.length);
        java.util.List<Beat> out = new java.util.ArrayList<>();
        for (int r = 0; r + 1 < b.length; r++) {
            int from = b[r], to = b[r + 1];
            for (int i = from; i < to; i++) {
                if (!early[i]) continue;
                Beat e = new Beat(); e.tS = rrTimeS[i]; e.p = pre[i] / L[i]; e.c = (pre[i] + post[i]) / (2 * L[i]); e.cq = cq[i]; e.rs = rs[i];
                R.flagged++;
                if (T == null) { e.type = CANNOT_TELL; e.why = "no average beat of " + MIN_TEMPLATE + " regular beats"; }
                else {
                    // expected-beat check: a normal-size QRS where the beat was due (FIX ROUND S7: skipped when the beat has no reference gap L, as ECTOPY feat.py; was a search around the previous beat)
                    boolean noL = Double.isNaN(L[i]);
                    if (!noL) {
                        int prevPos = i > from ? pos[i - 1] : (int) Math.round((rrTimeS[i] - rrMs[i] / 1000.0) * FS);
                        int ex = prevPos + (int) Math.round(L[i] * FS / 1000.0), nxt = i + 1 < to ? pos[i + 1] : Integer.MAX_VALUE;
                        double bc = -2, ba = Double.NaN;
                        for (int lg = -EB_LAG; lg <= EB_LAG; lg += 2) {
                            int c = ex + lg;
                            if (Math.abs(c - pos[i]) < EB_AWAY || (nxt != Integer.MAX_VALUE && Math.abs(c - nxt) < EB_AWAY)) continue;
                            double[] s = window(y, c, Q0, Q1); if (s == null) continue;
                            double cc = corr(s, 0, T); if (cc > bc) { bc = cc; ba = ptp(s, 0, s.length) / (tpp + 1e-12); }
                        }
                        if (bc > -2) { e.eb = bc; e.ebAm = ba; }
                    }
                    String[] why = new String[1];
                    e.type = decide(e.cq, R.medianCorr, neighbourCorr(cq, early, i, from, to), noL, e.eb, e.ebAm, e.c, e.rs, why); e.why = why[0];
                }
                // was: if (e.type == UPPER) R.upper++; else if (e.type == LOWER) R.lower++; else if (e.type == NOT_EARLY) R.notEarly++; else R.cannotTell++;      // 0.150.0 E2 (was)
                if (e.type == UPPER) R.upper++; else if (e.type == LOWER) R.lower++; else if (e.type == UNCLEAR) R.unclear++; else if (e.type == NOT_EARLY) R.notEarly++; else R.cannotTell++;      // 0.150.0 E2
                out.add(e);
            }
        }
        R.beats = out.toArray(new Beat[0]);
        return R;
    }

    /** FIX ROUND S7 (REVIEW148C SHOULD-7): the type in ECTOPY final_mg.py's order (scripts/final_mg.py final_type): 'cannot tell' first (no QRS correlation, the reading's median
     *  correlation under 0.6, the neighbours' median under 0.90; a neighbour value that cannot be made (NaN) is neutral, as final_mg), then 'not an early beat' (a normal-size QRS where
     *  the beat was due, or C < 0.6), then lower / upper. A beat without a reference gap L (NaN; the run split differently) is 'cannot tell' after the first three checks
     *  (the reviewer's guard; final_mg's feat.py would skip the gate and type it by shape). Pure; why[0] gets the reason. */
    static int decide(double cqv, double medianCorr, double nb, boolean noL, double eb, double ebAm, double c, double rsv, String[] why) {
        String w; int t;
        if (Double.isNaN(cqv)) { t = CANNOT_TELL; w = "no clean signal at the beat"; }
        else if (Double.isNaN(medianCorr) || medianCorr < MEDIAN_CORR_MIN) { t = CANNOT_TELL; w = "the reading's beats were not alike enough"; }
        else if (!Double.isNaN(nb) && nb < NEIGHBOUR_CORR_MIN) { t = CANNOT_TELL; w = "the beats around it were noisy"; }
        else if (noL) { t = CANNOT_TELL; w = "no usual gap to compare it with"; }
        else if (!Double.isNaN(eb) && !Double.isNaN(ebAm) && eb > EB_CORR && ebAm > EB_AMP) { t = NOT_EARLY; w = "a normal beat sat where one was due"; }
        else if (!Double.isNaN(c) && c < C_NOT_EARLY) { t = NOT_EARLY; w = "the two gaps were too short for an early beat and its pause"; }
        else if (cqv < CQ_LOWER || rsv > RS_LOWER) { t = LOWER; w = "its QRS differs from your usual beat"; }
        // was: else { t = UPPER; w = "its QRS matches your usual beat"; }      // 0.150.0 E2 (was)
        else if (!Double.isNaN(c) && c < C_UPPER_MAX) { t = UPPER; w = "its QRS matches your usual beat"; }      // 0.150.0 E2: 'upper' only with an incomplete pause
        else { t = UNCLEAR; w = Double.isNaN(c) ? "its QRS matches your usual beat, but the pause after it could not be measured" : "its QRS matches your usual beat, but the pause after it was full"; }      // 0.150.0 E2: full pause (or none measured): type unclear
        if (why != null && why.length > 0) why[0] = w;
        return t;
    }

    /** The 4 + 4 neighbours' median QRS correlation (non-early beats of the same run). */
    static double neighbourCorr(double[] cq, boolean[] early, int i, int from, int to) {
        double[] v = new double[8]; int c = 0;
        for (int q = Math.max(from, i - 4); q < i; q++) if (!early[q] && !Double.isNaN(cq[q])) v[c++] = cq[q];
        for (int q = i + 1; q < Math.min(to, i + 5); q++) if (!early[q] && !Double.isNaN(cq[q])) v[c++] = cq[q];
        return c == 0 ? Double.NaN : NnFilter.median(v, c);
    }

    /** y[p + a .. p + b) or null when it leaves the trace or holds NaN. */
    static double[] window(double[] y, int p, int a, int b) {
        if (p + a < 0 || p + b > y.length) return null;
        double[] s = Arrays.copyOfRange(y, p + a, p + b);
        for (double v : s) if (Double.isNaN(v)) return null;
        return s;
    }
    static double corr(double[] s, int off, double[] T) {
        int n = T.length; double ms = 0, mt = 0; for (int j = 0; j < n; j++) { ms += s[off + j]; mt += T[j]; } ms /= n; mt /= n;
        double sxy = 0, sxx = 0, syy = 0; for (int j = 0; j < n; j++) { double a = s[off + j] - ms, b = T[j] - mt; sxy += a * b; sxx += a * a; syy += b * b; }
        return sxy / (Math.sqrt(sxx * syy) + 1e-12);
    }
    static double resid(double[] s, int off, double[] T) {
        int n = T.length; double ms = 0, mt = 0; for (int j = 0; j < n; j++) { ms += s[off + j]; mt += T[j]; } ms /= n; mt /= n;
        double d = 0, t = 0; for (int j = 0; j < n; j++) { double a = s[off + j] - ms, b = T[j] - mt; d += (a - b) * (a - b); t += b * b; }
        return Math.sqrt(d) / (Math.sqrt(t) + 1e-12);
    }
    static double ptp(double[] s, int a, int b) { double lo = Double.MAX_VALUE, hi = -Double.MAX_VALUE; for (int j = a; j < b; j++) { lo = Math.min(lo, s[j]); hi = Math.max(hi, s[j]); } return hi - lo; }

    /** Exact (Garwood) 95 % range of a Poisson count k: {lower, upper} of the mean count. */
    static double[] poisson95(int k) {
        double lo = k == 0 ? 0 : solve(k, true), hi = solve(k, false);
        return new double[] { lo, hi };
    }
    /** lower: P(X >= k | lam) = 0.025; upper: P(X <= k | lam) = 0.025 (bisection on the CDF). */
    private static double solve(int k, boolean lower) {
        double a = 0, b = Math.max(10, 4.0 * k + 20);
        for (int it = 0; it < 200; it++) {
            double m = (a + b) / 2, f = lower ? 1 - cdf(k - 1, m) - 0.025 : cdf(k, m) - 0.025;
            if (lower ? f > 0 : f < 0) b = m; else a = m;
        }
        return (a + b) / 2;
    }
    static double cdf(int k, double lam) { if (k < 0) return 0; double t = Math.exp(-lam), s = t; for (int i = 1; i <= k; i++) { t *= lam / i; s += t; } return Math.min(1, s); }

    /** Seen on 2 leads: mark each typed beat that a second lead (H10 or a second strap; its early-beat times on the same clock, s) also shows within TWO_LEADS_S. */
    static int seenOn2Leads(Result R, double[] otherEarlyS) {
        if (R == null || otherEarlyS == null) return 0;
        int c = 0;
        // was: for (Beat e : R.beats) { if (e.type != UPPER && e.type != LOWER) continue; for (double t : otherEarlyS) if (Math.abs(t - e.tS) <= TWO_LEADS_S) { e.twoLeads = true; c++; break; } }      // 0.150.0 E2 (was)
        for (Beat e : R.beats) { if (e.type != UPPER && e.type != LOWER && e.type != UNCLEAR) continue; for (double t : otherEarlyS) if (Math.abs(t - e.tS) <= TWO_LEADS_S) { e.twoLeads = true; c++; break; } }      // 0.150.0 E2: a 'type unclear' beat is a checked early beat too
        R.twoLeads = c; return c;
    }

    /** One line for the report, or "" when nothing was flagged. Rate per minute over the clean minutes with its exact Poisson range; never framed as risk. */
    static String line(Result R) {
        if (R == null || R.flagged == 0) return "";
        StringBuilder s = new StringBuilder();
        s.append(R.flagged).append(R.flagged == 1 ? " beat" : " beats").append(" came early by timing; checked on the trace: ");
        java.util.List<String> parts = new java.util.ArrayList<>();
        if (R.upper > 0) parts.add(R.upper + " likely from the upper chambers");
        if (R.lower > 0) parts.add(R.lower + " likely from the lower chambers");
        if (R.unclear > 0) parts.add(R.unclear + " early, type unclear (a QRS like your usual beat, but no shortened pause after it)");      // 0.150.0 E2
        if (R.notEarly > 0) parts.add(R.notEarly + " not an early beat (a normal beat sat where one was due, or the gaps did not fit)");
        if (R.cannotTell > 0) parts.add(R.cannotTell + " cannot tell");
        s.append(String.join(", ", parts)).append('.');
        int k = R.checked();
        if (k > 0 && !Double.isNaN(R.cleanMin) && R.cleanMin > 0) {
            double[] ci = poisson95(k);
            s.append(String.format(Locale.UK, " About %.2f per minute over %.1f clean minutes (range %.2f to %.2f).", k / R.cleanMin, R.cleanMin, ci[0] / R.cleanMin, ci[1] / R.cleanMin));
        }
        if (R.twoLeads > 0) s.append(' ').append(R.twoLeads).append(R.twoLeads == 1 ? " was" : " were").append(" seen on 2 leads.");
        s.append(" One wrist lead cannot be certain where a beat starts. Occasional early beats are common; frequent ones, or ones you feel with other symptoms, are worth showing to a doctor.");
        return s.toString();
    }
}
