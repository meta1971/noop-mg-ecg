package com.noop.mgecg;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

// FILE VERSION 0.144.0 (17 Dec 2026): (COMBINED) NEW. ONE COMBINED ECG FROM SEVERAL STRAPS (his words 17 Dec 17:52 'When I take an ECG reading with multiple devices, provide a combined amalgamated
// ECG waveform graph'). For copy A's lead-run result card (LeadSheet.combinedInto / drawCombined, LeadCombinedView). Pure Java 8, no Android classes. DISPLAY ONLY: nothing is stored, sent or exported.
//  (1) input per strap: its beat apex times on its own clock (the packet's strapStart + beatS) and its beat windows as recorded (the packet's windows: 400 ms before to 752 ms after each clean beat);
//      its lead as recorded (SixLead.leadOf: a strap recorded as minus a lead, '-I' / '-III', is turned over, exactly as the overlay and the H10 strip do);
//  (2) ALIGN by R peaks: the other strap's beats against the reference strap's (the run's anchor; else strap A; else the strap with most beats): the offset whose overlapping beats match best (share within 25 ms) over
//      +-0.45 x the reference's median R-R, at most 1 s (2 ms steps, round the expected offset = SixLead's clock offset when the join has one, else 0; near-ties toward it: review 144), then the median difference of the matched beats (two passes), and per gap-free stretch of the
//      reference (split at a gap over 2.5 s) its own median when it holds 5 or more matched beats. Strap clocks alone disagree by up to 0.23 s, so the ECG itself lines them up;
//  (3) each strap's trace on one 500 Hz grid of the reference clock: each beat window from half way after the previous beat to half way before the next (as the H10 strip), its level from its first
//      80 ms, sign-corrected, scaled so its median R equals the reference strap's (RELATIVE SCALE; the reference strap's own microvolts);
//  (4) the COMBINED trace = per-sample median of the straps present at that sample (the mean when two; none with one);
//  (5) averaged beats (each strap's and the combined trace's): the per-sample median over the reference's beats, 400 ms before to 752 ms after; NOISE = RMS of every beat minus its averaged beat,
//      200 ms before to 400 ms after the R wave (the beat-to-beat residual);
//  (6) LEAD II (DERIVED) = lead I + lead III (sign-corrected, as recorded, not rescaled; Einthoven holds to 0.3 % on his runs) when the run holds a lead-I strap and a lead-III strap;
//  (7) the H10 (copy A's own recording, when the H10 match of the card worked) is carried on the same clock for the stacked graph only (through that match's line); it is not part of the combined trace.
// Research display, not a diagnosis.
final class LeadCombined {
    private LeadCombined() {}

    static final int FS = 500;
    static final double SEARCH_S = 1.0, STEP_S = 0.002, NEAR_S = 0.025, SEG_GAP_S = 2.5, SPLICE_S = 2.0, MAX_SPAN_S = 600.0;
    static final int MIN_PAIRS = 10, MIN_SEG_PAIRS = 5, MIN_BEATS = 3;
    /** ... and at least this share of the fewer beats of the two straps must match (chance pairs of unrelated minutes stay far under it). */
    static final double MIN_SHARE = 0.5;
    static final double SEARCH_RR = 0.45, TIE_SHARE = 0.02;      // 0.144.0 REVIEWFIX: the lag search within +-0.45 x the reference's median R-R; near-ties (2 % of share) toward the expected offset
    /** Averaged-beat layout (as the packets' avgUv): PRE samples before the R wave, LEN samples. Noise window: NOISE_FROM .. NOISE_TO samples about the R wave. */
    static final int PRE = 200, LEN = 576, NOISE_FROM = -100, NOISE_TO = 200;

    /** One strap: letter, lead as recorded (SixLead.leadOf), beat apex times ABSOLUTE on its own clock (s), the windows parallel to them (uV as recorded, winPre samples before each apex, FS Hz),
     *  centreS = the expected lag of this strap against the reference (other minus reference, s; 0 when none). */
    static final class Strap {
        final String letter, lead; final double[] at; final float[][] win; final int winPre; final double centreS;
        Strap(String letter, String lead, double[] at, float[][] win, int winPre, double centreS) {
            this.letter = letter == null ? "" : letter; this.lead = lead == null ? "" : lead; this.at = at == null ? new double[0] : at; this.win = win == null ? new float[0][] : win;
            this.winPre = winPre; this.centreS = Double.isNaN(centreS) || Double.isInfinite(centreS) ? 0.0 : centreS;
        }
        boolean flip() { return lead.startsWith("-"); }
        /** The lead the corrected trace shows ("III" for '-III'). */
        String shows() { return lead.startsWith("-") ? lead.substring(1) : lead; }
        int beats() { return Math.min(at.length, win.length); }
    }

    /** The lag of one strap against the reference: other minus reference (s), matched beats, and per stretch of the reference its own lag. */
    static final class Lag {
        boolean ok; double lagS = Double.NaN; int pairs, of;
        double[] segFrom = new double[0], segTo = new double[0], segLag = new double[0];
        double at(double tOwn) {
            if (segLag.length == 0) return lagS;
            double t = tOwn - lagS; int best = 0; double bd = Double.POSITIVE_INFINITY;
            for (int i = 0; i < segLag.length; i++) { double d = t < segFrom[i] ? segFrom[i] - t : t > segTo[i] ? t - segTo[i] : 0.0; if (d < bd) { bd = d; best = i; } }
            return segLag[best];
        }
    }

    static final class Result {
        boolean ok; String why = "";
        String refLetter = ""; double refR = Double.NaN; double tBase;        // tBase: absolute seconds of grid time 0 is tBase + t0
        String[] letters = new String[0], leads = new String[0]; double[] lagMs = new double[0], rUv = new double[0]; int[] pairs = new int[0], of = new int[0];
        double t0; int n;                                                      // grid start (s from tBase, reference clock), grid length (samples at FS)
        float[][] trace = new float[0][];                                      // per used strap (same order as letters): sign-corrected, relative scale, NaN = no beat window
        float[] comb; int combFrom;                                            // the combined trace; how many straps it is made of at most
        float[] lead2; String lead2Of = "";                                    // derived lead II (uV as recorded), null when not derivable; "A + C"
        double[] beatT = new double[0];                                        // the reference's beats on the grid (s from t0)
        float[][] avg = new float[0][]; float[] combAvg, lead2Avg; int avgBeats;
        double[] noiseUv = new double[0]; double combNoiseUv = Double.NaN, bestNoiseUv = Double.NaN; String bestLetter = "";
        double[] h10T; float[] h10V;                                           // the H10 on the grid clock (s from t0) and its band-passed uV; null without the H10
        String[] dropped = new String[0];                                      // "B: only 4 of 61 beats matched"
    }

    // ------------------------------------------------------------------ helpers
    static int nearest(double[] a, double x) {
        int i = Arrays.binarySearch(a, x); if (i >= 0) return i;
        i = -i - 1; if (i <= 0) return 0; if (i >= a.length) return a.length - 1;
        return x - a[i - 1] <= a[i] - x ? i - 1 : i;
    }
    static double median(double[] v, int n) {
        if (n <= 0) return Double.NaN;
        double[] w = Arrays.copyOf(v, n); Arrays.sort(w);
        return n % 2 == 1 ? w[n / 2] : 0.5 * (w[n / 2 - 1] + w[n / 2]);
    }

    /** Beat-time lag of x against ref (both sorted, s): other minus reference. */
    static Lag lag(double[] ref, double[] x, double centre) {
        Lag g = new Lag(); g.of = x == null ? 0 : x.length;
        if (ref == null || x == null || ref.length < MIN_PAIRS || x.length < MIN_PAIRS) return g;
        // 0.144.0 REVIEWFIX begin
        // review 144 finding 3: a +-1 s search spans more than one beat, and a raw pair count lets the one-beat alias win when the straps' beat lists start / end on different beats and the
        // rhythm is very regular. The search is kept within +-0.45 x the reference's median R-R (and SEARCH_S), each offset is scored by the share of the beats that overlap the reference's span
        // which match, and near-ties (within TIE_SHARE) go to the offset nearest the expected one (centre: SixLead's offset, else 0).
        double[] rr = new double[ref.length - 1]; for (int i = 1; i < ref.length; i++) rr[i - 1] = ref[i] - ref[i - 1];
        double mrr = median(rr, rr.length), half = Double.isNaN(mrr) || !(mrr > 0) ? SEARCH_S : Math.min(SEARCH_S, SEARCH_RR * mrr);
        int steps = (int) Math.round(half / STEP_S); double[] share = new double[2 * steps + 1]; double best = -1;
        for (int s = -steps; s <= steps; s++) {
            double L = centre + s * STEP_S; int c = 0, o = 0;
            for (double v : x) { double y = v - L; if (y < ref[0] - NEAR_S || y > ref[ref.length - 1] + NEAR_S) continue; o++; int j = nearest(ref, y); if (Math.abs(ref[j] - y) <= NEAR_S) c++; }
            share[s + steps] = c >= MIN_PAIRS && o > 0 ? c / (double) o : -1;
            best = Math.max(best, share[s + steps]);
        }
        double bestL = centre; int bs = Integer.MAX_VALUE;
        for (int s = -steps; s <= steps; s++) if (best > 0 && share[s + steps] >= best - TIE_SHARE && Math.abs(s) < bs) { bs = Math.abs(s); bestL = centre + s * STEP_S; }
        // 0.144.0 REVIEWFIX end
        double L = bestL; double[] rt = new double[x.length], dd = new double[x.length]; int np = 0;
        for (int pass = 0; pass < 3; pass++) {
            np = 0;
            for (double v : x) { int j = nearest(ref, v - L); double d = v - ref[j]; if (Math.abs(d - L) <= NEAR_S) { rt[np] = ref[j]; dd[np] = d; np++; } }
            if (np < MIN_PAIRS) break;
            L = median(dd, np);
        }
        g.pairs = np;
        if (np < MIN_PAIRS || np < MIN_SHARE * Math.min(x.length, ref.length)) return g;
        g.lagS = L; g.ok = true;
        // per gap-free stretch of the reference
        List<double[]> segs = new ArrayList<>(); double a0 = ref[0];
        for (int i = 1; i <= ref.length; i++) if (i == ref.length || ref[i] - ref[i - 1] > SEG_GAP_S) { segs.add(new double[] { a0, ref[i - 1] }); if (i < ref.length) a0 = ref[i]; }
        g.segFrom = new double[segs.size()]; g.segTo = new double[segs.size()]; g.segLag = new double[segs.size()];
        double[] w = new double[np];
        for (int k = 0; k < segs.size(); k++) {
            double f = segs.get(k)[0], t = segs.get(k)[1]; int m = 0;
            for (int i = 0; i < np; i++) if (rt[i] >= f && rt[i] <= t) w[m++] = dd[i];
            g.segFrom[k] = f; g.segTo[k] = t; g.segLag[k] = m >= MIN_SEG_PAIRS ? median(w, m) : L;
        }
        return g;
    }

    /** Level of a window: the median of its first 40 samples (80 ms), as the H10 strip. */
    static double base(float[] w) {
        int m = Math.min(40, w.length); double[] v = new double[m]; int k = 0;
        for (int i = 0; i < m; i++) if (!Float.isNaN(w[i])) v[k++] = w[i];
        return median(v, k);
    }

    /** Where beat oi - 1's window hands over to beat oi's: half way between the two R waves, moved inside the part both windows hold (a long beat gap: the later window's start, so no
     *  hole is left while the earlier window still holds samples); a beat gap longer than both windows leaves a gap. */
    static double splice(Strap s, int[] ord, double[] aligned, int oi) {
        double c0 = aligned[oi - 1], c1 = aligned[oi], mid = (c0 + c1) / 2;
        float[] w0 = s.win[ord[oi - 1]];
        double end0 = c0 + ((w0 == null ? 0 : w0.length) - 1 - s.winPre) / (double) FS, start1 = c1 - s.winPre / (double) FS;
        if (start1 > end0) return start1;      // no common part: the later window from its own start (the earlier one ends at its own end)
        return Math.max(start1, Math.min(end0, mid));
    }

    /** One strap's trace on the grid (n samples from t0, s from tBase): its windows at their aligned times, sign-corrected, times scale; NaN where no window. ord = beat order by time. */
    static float[] render(Strap s, int[] ord, double[] aligned, double t0, int n, double scale) {
        float[] out = new float[n]; Arrays.fill(out, Float.NaN);
        double sg = s.flip() ? -1.0 : 1.0;
        for (int oi = 0; oi < ord.length; oi++) {
            int i = ord[oi]; float[] w = s.win[i]; if (w == null || w.length < 2) continue;
            double c = aligned[oi], b = base(w); if (Double.isNaN(b)) continue;
            double from = oi > 0 && c - aligned[oi - 1] < SPLICE_S ? splice(s, ord, aligned, oi) : c - s.winPre / (double) FS;
            double to = oi + 1 < ord.length && aligned[oi + 1] - c < SPLICE_S ? splice(s, ord, aligned, oi + 1) : c + (w.length - 1 - s.winPre) / (double) FS;
            int k0 = (int) Math.max(0, Math.ceil((from - t0) * FS - 1e-9)), k1 = (int) Math.min(n - 1, Math.floor((to - t0) * FS + 1e-9));
            for (int k = k0; k <= k1; k++) {
                double pos = (t0 + k / (double) FS - c) * FS + s.winPre, r = Math.rint(pos);
                if (Math.abs(pos - r) < 1e-3) pos = r;      // on a sample (to 2 us): no interpolation
                int j = (int) Math.floor(pos); double f = pos - j;
                if (j < 0 || j >= w.length || (f > 0 && j + 1 >= w.length)) continue;
                double v = f > 0 ? w[j] * (1 - f) + w[j + 1] * f : w[j];
                if (Double.isNaN(v)) continue;
                out[k] = (float) (sg * (v - b) * scale);
            }
        }
        return out;
    }

    /** Per-sample median over the beats (windows PRE before each beat, LEN long) where >= MIN_BEATS are present; the beats used for noise are those with no gap in -300 .. +500 ms. */
    static float[] average(float[] x, double[] beatT, int[] used) {
        if (x == null) return null;
        int nb = beatT.length; float[][] m = new float[nb][]; int k = 0;
        for (double bt : beatT) {
            int c = (int) Math.round(bt * FS), a = c - PRE; if (a < 0 || a + LEN > x.length) continue;
            boolean whole = true; for (int j = c - 150; j < c + 250 && whole; j++) whole = !Float.isNaN(x[j]);
            if (!whole) continue;
            m[k++] = Arrays.copyOfRange(x, a, a + LEN);
        }
        if (used != null) used[0] = k;
        if (k < MIN_BEATS) return null;
        float[] avg = new float[LEN]; double[] col = new double[k];
        for (int j = 0; j < LEN; j++) { int q = 0; for (int i = 0; i < k; i++) if (!Float.isNaN(m[i][j])) col[q++] = m[i][j]; avg[j] = q >= MIN_BEATS ? (float) median(col, q) : Float.NaN; }
        return avg;
    }

    /** RMS of every whole beat minus the averaged beat, NOISE_FROM .. NOISE_TO samples about the R wave (uV of the trace). */
    static double noise(float[] x, float[] avg, double[] beatT) {
        if (x == null || avg == null) return Double.NaN;
        double ss = 0; long n = 0;
        for (double bt : beatT) {
            int c = (int) Math.round(bt * FS); if (c - PRE < 0 || c - PRE + LEN > x.length) continue;
            boolean whole = true; for (int j = c - 150; j < c + 250 && whole; j++) whole = !Float.isNaN(x[j]);
            if (!whole) continue;
            for (int j = NOISE_FROM; j < NOISE_TO; j++) { double a = avg[PRE + j]; if (Double.isNaN(a)) continue; double d = x[c + j] - a; ss += d * d; n++; }
        }
        return n == 0 ? Double.NaN : Math.sqrt(ss / n);
    }

    /** The section shows when two or more straps hold MIN_PAIRS or more beats with windows. */
    static boolean section(List<Strap> s) { if (s == null) return false; int c = 0; for (Strap x : s) if (x != null && x.beats() >= MIN_PAIRS) c++; return c >= 2; }

    // ------------------------------------------------------------------ the whole step
    /** straps: two or more; ref = the preferred reference (index into straps; -1 = strap A, else the strap with most beats); h10T / h10V: the H10 rows on the REFERENCE strap's clock (absolute s) and
     *  their band-passed uV (both null without the H10). Never throws. */
    static Result of(List<Strap> straps, int ref, double[] h10T, float[] h10V) {
        Result r = new Result();
        try {
            List<Strap> ok = new ArrayList<>(); List<Integer> okIdx = new ArrayList<>();
            if (straps != null) for (int i = 0; i < straps.size(); i++) { Strap s = straps.get(i); if (s != null && s.beats() >= MIN_PAIRS && s.winPre >= 0) { ok.add(s); okIdx.add(i); } }
            if (ok.size() < 2) { r.why = "fewer than two straps with " + MIN_PAIRS + " or more clean beats"; return r; }
            int ri = ref >= 0 ? okIdx.indexOf(ref) : -1;
            if (ri < 0) for (int i = 0; i < ok.size(); i++) if ("A".equals(ok.get(i).letter)) { ri = i; break; }
            if (ri < 0) { ri = 0; for (int i = 1; i < ok.size(); i++) if (ok.get(i).beats() > ok.get(ri).beats()) ri = i; }
            Strap R0 = ok.get(ri);
            r.tBase = Math.floor(R0.at[0]);
            // beat order by time and relative times, per strap
            int m = ok.size(); int[][] ord = new int[m][]; double[][] rel = new double[m][];
            for (int k = 0; k < m; k++) {
                Strap s = ok.get(k); int nb = s.beats(); Integer[] o = new Integer[nb]; for (int i = 0; i < nb; i++) o[i] = i;
                final double[] at = s.at; Arrays.sort(o, new java.util.Comparator<Integer>() { @Override public int compare(Integer x, Integer y) { return Double.compare(at[x], at[y]); } });
                ord[k] = new int[nb]; rel[k] = new double[nb]; for (int i = 0; i < nb; i++) { ord[k][i] = o[i]; rel[k][i] = at[o[i]] - r.tBase; }
            }
            // align every other strap on the reference's beats
            List<Integer> use = new ArrayList<>(); List<Lag> lags = new ArrayList<>(); List<String> drop = new ArrayList<>();
            for (int k = 0; k < m; k++) {
                if (k == ri) { Lag z = new Lag(); z.ok = true; z.lagS = 0; z.pairs = rel[k].length; z.of = rel[k].length; use.add(k); lags.add(z); continue; }
                Lag g = lag(rel[ri], rel[k], ok.get(k).centreS);
                if (g.ok) { use.add(k); lags.add(g); } else drop.add(ok.get(k).letter + ": only " + g.pairs + " of " + g.of + " beats matched strap " + R0.letter + "'s");
            }
            r.dropped = drop.toArray(new String[0]);
            if (use.size() < 2) { r.why = "the straps' beats do not line up (not the same minutes?)" + (drop.isEmpty() ? "" : ": " + drop.get(0)); return r; }
            // aligned times, R sizes (sign-corrected), scales
            int u = use.size(); double[][] al = new double[u][]; double[] rr = new double[u];
            for (int q = 0; q < u; q++) {
                int k = use.get(q); Strap s = ok.get(k); Lag g = lags.get(q);
                al[q] = new double[rel[k].length]; for (int i = 0; i < al[q].length; i++) al[q][i] = rel[k][i] - g.at(rel[k][i]);
                double[] ap = new double[s.beats()]; int na = 0; double sg = s.flip() ? -1 : 1;
                for (int i = 0; i < s.beats(); i++) { float[] w = s.win[i]; if (w == null || s.winPre >= w.length) continue; double b = base(w); if (Double.isNaN(b) || Float.isNaN(w[s.winPre])) continue; ap[na++] = sg * (w[s.winPre] - b); }
                rr[q] = median(ap, na);
            }
            int rq = use.indexOf(ri);
            double refR = Math.abs(rr[rq]);
            if (!(refR > 0)) { r.why = "strap " + R0.letter + " has no R wave to scale on"; return r; }
            // the grid
            double t0 = Double.POSITIVE_INFINITY, t1 = Double.NEGATIVE_INFINITY;
            for (int q = 0; q < u; q++) { Strap s = ok.get(use.get(q)); double[] a = al[q]; if (a.length == 0) continue; t0 = Math.min(t0, a[0] - s.winPre / (double) FS); t1 = Math.max(t1, a[a.length - 1] + 1.2); }
            t0 = Math.floor(t0 * FS) / FS; t1 = Math.min(t1, t0 + MAX_SPAN_S);
            int n = (int) Math.ceil((t1 - t0) * FS) + 1;
            r.t0 = t0; r.n = n; r.refLetter = R0.letter; r.refR = refR;
            r.letters = new String[u]; r.leads = new String[u]; r.lagMs = new double[u]; r.rUv = new double[u]; r.pairs = new int[u]; r.of = new int[u]; r.trace = new float[u][];
            int iI = -1, iIII = -1;
            for (int q = 0; q < u; q++) {
                Strap s = ok.get(use.get(q));
                r.letters[q] = s.letter; r.leads[q] = s.shows(); r.lagMs[q] = lags.get(q).lagS * 1000.0; r.rUv[q] = rr[q]; r.pairs[q] = lags.get(q).pairs; r.of[q] = lags.get(q).of;
                double sc = Math.abs(rr[q]) > 0 ? refR / Math.abs(rr[q]) : Double.NaN;
                r.trace[q] = Double.isNaN(sc) ? new float[n] : render(s, ord[use.get(q)], al[q], t0, n, sc);
                if (Double.isNaN(sc)) Arrays.fill(r.trace[q], Float.NaN);
                if ("III".equals(s.shows()) && iIII < 0) iIII = q;
            }
            for (int q = 0; q < u; q++) if ("I".equals(r.leads[q]) && (iI < 0 || q == rq || ("A".equals(r.letters[q]) && iI != rq))) iI = q;      // lead I: the reference strap, else strap A, else the first
            // the combined trace
            float[] cb = new float[n]; double[] v = new double[u]; int most = 0;
            for (int k = 0; k < n; k++) {
                int c = 0; for (int q = 0; q < u; q++) { float x = r.trace[q][k]; if (!Float.isNaN(x)) v[c++] = x; }
                most = Math.max(most, c);
                cb[k] = c < 2 ? Float.NaN : c == 2 ? (float) (0.5 * (v[0] + v[1])) : (float) median(v, c);
            }
            r.comb = cb; r.combFrom = most;
            // derived lead II = I + III (as recorded, sign-corrected, not rescaled)
            if (iI >= 0 && iIII >= 0 && iI != iIII) {
                float[] a = render(ok.get(use.get(iI)), ord[use.get(iI)], al[iI], t0, n, 1.0), b = render(ok.get(use.get(iIII)), ord[use.get(iIII)], al[iIII], t0, n, 1.0);
                float[] l2 = new float[n]; for (int k = 0; k < n; k++) l2[k] = Float.isNaN(a[k]) || Float.isNaN(b[k]) ? Float.NaN : a[k] + b[k];
                r.lead2 = l2; r.lead2Of = r.letters[iI] + " + " + r.letters[iIII];
            }
            // averaged beats and noise on the reference's beats
            double[] bt = new double[al[rq].length]; int nb = 0;
            for (double x : al[rq]) { double y = x - t0; if (y >= 0 && y * FS < n) bt[nb++] = y; }
            r.beatT = Arrays.copyOf(bt, nb);
            r.avg = new float[u][]; r.noiseUv = new double[u];
            for (int q = 0; q < u; q++) { r.avg[q] = average(r.trace[q], r.beatT, null); r.noiseUv[q] = noise(r.trace[q], r.avg[q], r.beatT); }
            int[] usedB = { 0 };
            r.combAvg = average(r.comb, r.beatT, usedB); r.avgBeats = usedB[0]; r.combNoiseUv = noise(r.comb, r.combAvg, r.beatT);
            if (r.lead2 != null) r.lead2Avg = average(r.lead2, r.beatT, null);
            for (int q = 0; q < u; q++) if (!Double.isNaN(r.noiseUv[q]) && (Double.isNaN(r.bestNoiseUv) || r.noiseUv[q] < r.bestNoiseUv)) { r.bestNoiseUv = r.noiseUv[q]; r.bestLetter = r.letters[q]; }
            // the H10 on the grid clock (stacked graph only)
            if (h10T != null && h10V != null && h10T.length == h10V.length && h10T.length > 1) {
                double lo = r.tBase + t0, hi = lo + (n - 1) / (double) FS; int a = 0, z = h10T.length;
                while (a < z && h10T[a] < lo) a++;
                int e = a; while (e < z && h10T[e] <= hi) e++;
                if (e - a > 1) { r.h10T = new double[e - a]; r.h10V = new float[e - a]; for (int i = a; i < e; i++) { r.h10T[i - a] = h10T[i] - lo; r.h10V[i - a] = h10V[i]; } }
            }
            r.ok = r.comb != null && r.combAvg != null;
            if (!r.ok) r.why = "too few beats where two or more straps overlap";
        } catch (Throwable e) { r.ok = false; r.why = "could not work it out (" + e.getClass().getSimpleName() + ")"; }
        return r;
    }

    // ------------------------------------------------------------------ words and log
    /** The card's plain-word lines; tag = ScaleSetting.tag() after strap microvolt figures (the app's rule until the scale is verified). */
    static List<String> lines(Result r, String tag) {
        List<String> out = new ArrayList<>(); String tg = tag == null || tag.trim().isEmpty() ? "" : " " + tag.trim();
        if (r == null) return out;
        if (!r.ok) { out.add("Combined ECG: " + (r.why.isEmpty() ? "not worked out" : r.why) + "."); return out; }
        StringBuilder who = new StringBuilder();
        for (int q = 0; q < r.letters.length; q++) who.append(q == 0 ? "" : ", ").append(r.letters[q]).append(" lead ").append(r.leads[q].isEmpty() ? "?" : r.leads[q]);
        out.add(String.format(Locale.UK, "Combined from %d straps (%s); noise %.1f uV vs best single %.1f uV (strap %s)%s.", r.letters.length, who, r.combNoiseUv, r.bestNoiseUv, r.bestLetter, tg));
        StringBuilder lg = new StringBuilder("Lined up on the R waves against strap " + r.refLetter + ":");
        boolean any = false;
        for (int q = 0; q < r.letters.length; q++) { if (r.letters[q].equals(r.refLetter) && Math.abs(r.lagMs[q]) < 1e-9) continue; lg.append(any ? "," : "").append(String.format(Locale.UK, " strap %s %+.0f ms (%d of %d beats matched)", r.letters[q], r.lagMs[q], r.pairs[q], r.of[q])); any = true; }
        out.add(lg.append(". Relative scale: every strap scaled to strap ").append(r.refLetter).append(String.format(Locale.UK, "'s median R (%.0f uV%s).", r.refR, tg)).toString());
        out.add("Noise = the beat-to-beat scatter (RMS), 200 ms before to 400 ms after each R wave. The combined trace is the per-sample median of the straps (the mean when two); it is clearest when the straps share a lead.");
        { boolean same = true; for (String ld : r.leads) same &= ld.equals(r.leads[0]); if (!same) out.add("Combined trace blends different leads: a picture of the beat, not one standard lead."); }      // 0.144.0 REVIEWFIX: review 144 finding 4
        if (r.lead2 != null) out.add("Lead II (derived) = lead I + lead III (straps " + r.lead2Of + "), as recorded, not rescaled (Einthoven).");
        if (r.h10T != null) out.add("The H10 is drawn on the same clock (through the H10 match above), on its own scale; it is not part of the combined trace.");
        for (String d : r.dropped) out.add("Left out: strap " + d + ".");
        return out;
    }

    /** LEAD_COMBINED log line (numbers only). */
    static String log(String key, Result r) {
        if (r == null) return "LEAD_COMBINED key=" + key + " none";
        if (!r.ok) return "LEAD_COMBINED key=" + key + " ok=0 why=" + r.why.replace(' ', '_');
        StringBuilder lt = new StringBuilder(), ld = new StringBuilder(), lg = new StringBuilder(), pr = new StringBuilder(), nz = new StringBuilder();
        for (int q = 0; q < r.letters.length; q++) {
            String c = q == 0 ? "" : ",";
            lt.append(c).append(r.letters[q]); ld.append(c).append(r.leads[q].isEmpty() ? "?" : r.leads[q]); lg.append(c).append(String.format(Locale.US, "%+.1f", r.lagMs[q]));
            pr.append(c).append(r.pairs[q]); nz.append(c).append(String.format(Locale.US, "%.1f", r.noiseUv[q]));
        }
        return String.format(Locale.US, "LEAD_COMBINED key=%s ok=1 n=%d ref=%s letters=%s leads=%s lags_ms=%s pairs=%s noise_uv=%s comb_uv=%.1f best_uv=%.1f best=%s lead2=%d h10=%d beats=%d dropped=%d",
                key, r.letters.length, r.refLetter, lt, ld, lg, pr, nz, r.combNoiseUv, r.bestNoiseUv, r.bestLetter, r.lead2 != null ? 1 : 0, r.h10T != null ? 1 : 0, r.avgBeats, r.dropped.length);
    }
}
