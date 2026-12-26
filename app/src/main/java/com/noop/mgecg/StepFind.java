package com.noop.mgecg;

// FILE VERSION 0.155.0 (25 Dec 2026): NEW (STEPFIND). The plain-words answer on the card of a 'B   Cell steps' run: how many battery steps are in the reading, how big they are, the scale they give, good or
//   noisy. The scorer CellStepFit looks for a jump between 3 and 3 samples: with strong mains hum its own limit went to 25,500 counts and it could find none of the good steps of a bench run (about 24,000 counts).
//   Here: the mean of 20 ms (one whole mains turn, so the hum drops out) after a point less the mean of 20 ms before it, 5 samples left out on each side; limit 9,000 counts or half of the expected step,
//   whichever is larger. The height is read after the strap's own decay (0.40 s) is undone: a step plus one common slope on seven 20 ms means on each side. A jump counts as a step only when the line fits,
//   no second jump stands beside it, the second around it is quiet, and its size can belong to the typed numbers. One jump is not a result: movement on a real arm makes one now and then. Steps are only
//   reported as a set of MIN_SET or more with MIN_WAY or more in both directions.
//   Descriptive: the registered verdict, 'Use this K' and every cellstep_ note stay CellStepFit's. The limits were chosen with real bench runs in view. Pure Java, no Android.

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

final class StepFind {
    private StepFind() { }

    static final int FS = 500, W = 10, GAP = 5, SIDE = 7;
    static final double TAU = 0.40, LIMIT = 9000, SHARE = 0.5, MAX_SHARE = 1.7;
    /** The fit's leftover (share of the height, never under 1,000 or over 2,500 counts), the largest other jump within 0.12 s, and the usual jump size in the second before and after (90 % of points), both against this jump. */
    static final double REST = 0.07, REST_LO = 1000, REST_HI = 2500, SECOND = 0.35, QUIET = 0.35;
    static final int MIN_SET = 4, MIN_WAY = 2, GOOD_N = 5;
    static final double GOOD_SPREAD = 0.08;

    static final class Edge { double t, h, rest; boolean clipped; int slot = -1; }
    static final class Res {
        double v, limit, size = Double.NaN, spread = Double.NaN, scale = Double.NaN;
        final List<Edge> steps = new ArrayList<>(), clipped = new ArrayList<>();
        int up, down, slots, clippedSlots;
        /** Enough steps, in both directions, to be battery steps and not single jolts. */
        boolean set() { return steps.size() >= MIN_SET && up >= MIN_WAY && down >= MIN_WAY; }
        /** The step is big enough to reach the strap's limit (at its higher possible gain, 30 % spared for a sample that starts off zero), and four of the six planned switch times have an edge, two or more of them at the limit. */
        boolean over() { return 1000 * v / CellStepFit.K160 >= 0.7 * CellStepFit.RAIL && clippedSlots >= 2 && clippedSlots + slots >= 4; }
        boolean good() { return set() && !over() && steps.size() >= GOOD_N && slots >= GOOD_N && spread <= GOOD_SPREAD; }
        int found() { return set() ? steps.size() : 0; }
    }

    /** P: the run on its 500 Hz grid (SimLadder.cellPull). vMv: the step the typed numbers give, mV. */
    static Res find(CellStepFit.Pull P, double vMv) {
        Res r = new Res(); r.v = vMv; double exp = vMv > 0 ? 1000 * vMv / CellStepFit.K120 : 0; r.limit = Math.max(LIMIT, SHARE * exp); double most = exp > 0 ? MAX_SHARE * exp : Double.POSITIVE_INFINITY;
        if (P == null || P.n < 5 * FS) return r;
        int n = P.n; boolean[] bad = new boolean[n], clip = new boolean[n]; double[] c = new double[n + 1]; int[] cb = new int[n + 1]; double sum = 0; int ok = 0;
        for (int i = 0; i < n; i++) {
            boolean nan = Double.isNaN(P.y[i]); bad[i] = nan || P.lo[i]; clip[i] = !nan && (P.rail[i] || Math.abs(P.y[i]) >= 126900);
            c[i + 1] = c[i] + (nan ? 0 : P.y[i]); cb[i + 1] = cb[i] + (bad[i] ? 1 : 0); if (!bad[i]) { sum += P.y[i]; ok++; }
        }
        if (ok < 5 * FS) return r;
        double mean = sum / ok; double[] J = new double[n], A = new double[n], u = new double[n + 1]; int half = GAP + W;      // u: running sum of the signal with the strap's decay undone
        for (int i = Math.max(half, 3 * FS); i < n - half; i++) if (cb[i + half] == cb[i - half]) { J[i] = (c[i + half] - c[i + GAP] - c[i - GAP] + c[i - half]) / W; A[i] = Math.abs(J[i]); }
        { double run = 0; for (int i = 0; i < n; i++) { double v = Double.isNaN(P.y[i]) ? 0 : P.y[i] - mean; run += v; u[i + 1] = u[i] + v + run / (TAU * FS); } }
        int skip = 0;
        for (int i = 0; i < n; i++) {
            if (!(A[i] > r.limit)) continue;
            int p = i, e = i; while (e < n && A[e] > r.limit) { if (A[e] > A[p]) p = e; e++; }
            i = e;
            if (p < skip || top(A, p - 30, p + 31) > A[p]) continue;
            Edge d = new Edge(); d.t = p / (double) FS; d.h = J[p];
            boolean cut = false, fast = false; for (int k = Math.max(0, p - half); k < Math.min(n, p + 100); k++) { cut |= clip[k]; fast |= P.fr[k]; }
            if (cut) {
                if (p >= FS && !hit(clip, p - FS, p - half) && share90(A, p - FS, p - 30) <= QUIET * r.limit) { d.clipped = true; r.clipped.add(d); skip = p + FS; }
                continue;
            }
            int a = p - GAP - SIDE * W, b = p + GAP + SIDE * W; if (fast || a < 0 || b > n || cb[b] != cb[a]) continue;
            double[] q = line(u, p); d.h = q[0]; d.rest = q[1]; double H = Math.abs(d.h);
            if (Math.signum(d.h) != Math.signum(J[p]) || H < r.limit || H > most || d.rest > Math.max(REST_LO, Math.min(REST_HI, REST * H))) continue;
            if (Math.max(top(A, p - 60, p - 20), top(A, p + 21, p + 61)) > SECOND * A[p] || Math.max(0, share90(A, p - FS, p - 30, p + 31, p + FS)) > QUIET * H) continue;
            r.steps.add(d); if (d.h > 0) r.up++; else r.down++;
        }
        r.slots = slots(r.steps); r.clippedSlots = slots(r.clipped);
        if (!r.steps.isEmpty()) {
            double[] h = new double[r.steps.size()], w = new double[h.length]; for (int k = 0; k < h.length; k++) h[k] = Math.abs(r.steps.get(k).h);
            r.size = CellStepFit.median(h.clone()); for (int k = 0; k < h.length; k++) w[k] = Math.abs(h[k] - r.size); r.spread = 1.4826 * CellStepFit.median(w) / r.size; r.scale = vMv > 0 ? 1000 * vMv / r.size : Double.NaN;
        }
        return r;
    }

    /** {height, leftover rms}: a step at p and one common slope through seven 20 ms means on each side (least squares); u = running sum. */
    private static double[] line(double[] u, int p) {
        double[] m = new double[2 * SIDE], t = new double[2 * SIDE];
        for (int j = 0; j < SIDE; j++) {
            int a = p - GAP - (SIDE - j) * W, b = p + GAP + j * W; m[j] = (u[a + W] - u[a]) / W; t[j] = a + W / 2.0 - p; m[SIDE + j] = (u[b + W] - u[b]) / W; t[SIDE + j] = b + W / 2.0 - p;
        }
        double m0 = 0, m1 = 0, t0 = 0, t1 = 0; for (int j = 0; j < SIDE; j++) { m0 += m[j] / SIDE; t0 += t[j] / SIDE; m1 += m[SIDE + j] / SIDE; t1 += t[SIDE + j] / SIDE; }
        double sxy = 0, sxx = 0; for (int j = 0; j < SIDE; j++) { sxy += (t[j] - t0) * (m[j] - m0) + (t[SIDE + j] - t1) * (m[SIDE + j] - m1); sxx += (t[j] - t0) * (t[j] - t0) + (t[SIDE + j] - t1) * (t[SIDE + j] - t1); }
        double k = sxy / sxx, h = (m1 - k * t1) - (m0 - k * t0), s = 0;
        for (int j = 0; j < SIDE; j++) { double x = m[j] - m0 - k * (t[j] - t0), y = m[SIDE + j] - m1 - k * (t[SIDE + j] - t1); s += x * x + y * y; }
        return new double[] { h, Math.sqrt(s / (2 * SIDE - 3)) };
    }
    private static boolean hit(boolean[] v, int a, int b) { for (int i = Math.max(0, a); i < Math.min(v.length, b); i++) if (v[i]) return true; return false; }
    private static double top(double[] v, int a, int b) { double m = 0; for (int i = Math.max(0, a); i < Math.min(v.length, b); i++) m = Math.max(m, v[i]); return m; }
    /** The value 90 % of the points of the ranges {from, to, from, to ...} stay under. */
    private static double share90(double[] v, int... r) {
        int n = 0; for (int k = 0; k < r.length; k += 2) n += Math.max(0, Math.min(v.length, r[k + 1]) - Math.max(0, r[k])); if (n == 0) return 0;
        double[] w = new double[n]; int m = 0; for (int k = 0; k < r.length; k += 2) for (int i = Math.max(0, r[k]); i < Math.min(v.length, r[k + 1]); i++) w[m++] = v[i];
        Arrays.sort(w); return w[(int) (0.9 * (n - 1))];
    }
    /** How many of the six planned switch times (1:00 to 6:00) have an edge within 25 s in the planned direction; a run wired the other way round counts the same. */
    private static int slots(List<Edge> l) {
        int same = 0, other = 0;
        for (int s = 0; s < 6; s++) { boolean a = false, b = false; for (Edge e : l) if (Math.abs(e.t - CellStepFit.SCHED_T[s]) <= CellStepFit.SCHED_TOL) { if (e.h * CellStepFit.SCHED_S[s] > 0) { a = true; e.slot = s; } else b = true; } if (a) same++; if (b) other++; }
        return Math.max(same, other);
    }

    // ------------------------------------------------------------------ words
    static final String AGAIN = "NOISY: repeat with a gel pad or a damp finger.";
    /** The first paragraph of the card. */
    static String card(Res r, double appUv) {
        StringBuilder s = new StringBuilder("STEPS FOUND: ");
        if (r.over()) return s.append(r.clippedSlots).append(" that hit the strap's limit, so their size cannot be read. TOO BIG: use a smaller resistor R2 and repeat.").toString();
        if (!r.set()) return s.append("none").append(r.steps.isEmpty() ? "" : " that belong together (" + r.steps.size() + (r.steps.size() == 1 ? " single jump" : " single jumps") + ")").append(". ").append(AGAIN).append(" Check the switch too.").toString();
        s.append(r.steps.size()).append(" (").append(r.up).append(" up, ").append(r.down).append(" down), about ").append(String.format(Locale.UK, "%,d", 100 * Math.round(r.size / 100))).append(" counts each; they differ by about ").append(Math.max(1, Math.round(100 * r.spread))).append(" %. ");
        s.append(r.good() ? "GOOD." : AGAIN);
        if (!r.clipped.isEmpty()) s.append(" ").append(r.clipped.size()).append(" more hit the strap's limit and ").append(r.clipped.size() == 1 ? "is" : "are").append(" left out.");
        if (r.scale > 0) s.append(String.format(Locale.UK, "\nWith the numbers you typed (%.2f mV) that gives about %.4f µV per count%s. The app uses %.4f.", r.v, r.scale, r.good() ? ", an estimate" : ", a rough guess only", appUv));
        return s.toString();
    }
    static final String BELOW = "Below is the older, stricter check. If the two differ, the older one counts for the scale; but it can miss steps when the mains hum is strong.";

    static Map<String, String> notes(Res r) {
        Map<String, String> m = new LinkedHashMap<>(); StringBuilder t = new StringBuilder();
        for (Edge e : r.steps) t.append(t.length() > 0 ? ";" : "").append(String.format(Locale.US, "%.2f/%.0f", e.t, e.h));
        m.put("stepfind_n", r.found() + " of " + r.steps.size() + " jumps; up " + r.up + " down " + r.down + " slots " + r.slots + " clipped " + r.clipped.size()); m.put("stepfind_word", r.over() ? "too big" : r.good() ? "good" : r.set() ? "noisy" : "none");
        if (r.steps.size() > 0) { m.put("stepfind_counts", String.format(Locale.US, "%.0f", r.size)); m.put("stepfind_spread_pct", String.format(Locale.US, "%.1f", 100 * r.spread)); m.put("stepfind_edges", t.toString()); }
        if (r.set() && r.scale > 0) m.put("stepfind_K", String.format(Locale.US, "%.5f", r.scale));
        m.put("stepfind_limit", String.format(Locale.US, "%.0f", r.limit)); return m;
    }
}
