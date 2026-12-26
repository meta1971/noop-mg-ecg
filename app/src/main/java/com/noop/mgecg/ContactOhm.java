package com.noop.mgecg;

// FILE VERSION 0.155.0 (25 Dec 2026): NEW (CONTACTOHM). The strap's two contact values I and Q (frame bytes 1534 on, 11 pairs a second) in words: a rough contact resistance.
//   Strap A only has resistor runs (a ladder of resistors on the bench): 0 = 77/-20, 10 k 81/-21, 47 k 97/-26, 100 k 118/-31, 200 k 155/-35, 300 k 189/-34, 470 k 236/-25, 1 M 327/+21, open 427/+252. The curve
//   between them is a model set by two measured points (100.4 k and open). A plain resistor pulls Q down first; dry foil or dry skin pushes it up, so I and Q together tell dry from a resistor.
//   The strap's own contact bit goes at about I = 200 (near 330 k). Under 10 k the values lie 1 to 5 units apart: not told apart further. Straps B and C start from other values (60.5/-30 and 62.5/-27) and had
//   no resistor run: only good / weaker / none against their own start. The words say contact, not noise: checked on real readings, the two do not go together. Nothing here stops or delays a reading. Pure Java, no Android.

import java.util.List;

final class ContactOhm {
    private ContactOhm() { }

    static final double[] OHM_K = { 0, 4.7, 10, 47, 100, 200, 300, 470, 1000 }, I_A = { 77, 79, 81, 97, 118, 155, 189, 236, 327 }, Q_A = { -20, -20, -21, -26, -31, -35, -34, -25, 21 };
    /** At or over this the strap calls the contact lost (C a little earlier: in 472 seconds without contact its I was 189 or more, in all but 5 of 5,898 with contact 185 or less). A Q far over any closed contact means open too. */
    static final double I_NONE = 200, I_NONE_C = 186, Q_NONE = 100;
    /** Q this far above the resistor curve = dry; I must have left its floor. */
    static final double DRY_Q = 8, I_GOOD = 79.5, I_10K = 82.5;
    static final double[] FLOOR_B = { 60.5, -30 }, FLOOR_C = { 62.5, -27 };
    /** B and C: I this far over the floor, or Q this far above it, = weaker. */
    static final double WEAKER = 8;
    static final int UNKNOWN = 0, GOOD = 1, UNDER_10K = 2, ABOUT = 3, DRY = 4, WEAK = 5, NONE = 6;

    static int kind(double i, double q, String strap) {
        if (Double.isNaN(i) || Double.isNaN(q) || i <= 0) return UNKNOWN;
        if (i >= ("C".equals(strap) ? I_NONE_C : I_NONE) || q >= Q_NONE) return NONE;
        if ("B".equals(strap) || "C".equals(strap)) { double[] f = "B".equals(strap) ? FLOOR_B : FLOOR_C; return i - f[0] >= WEAKER || q - f[1] >= WEAKER + 4 ? WEAK : GOOD; }
        if (!"A".equals(strap)) return UNKNOWN;
        if (i >= I_10K && q - at(i, I_A, Q_A) >= DRY_Q) return DRY;
        return i < I_GOOD ? GOOD : i < I_10K ? UNDER_10K : ABOUT;
    }
    /** Strap A, a plain resistor: thousands of ohm, rounded to 20, 50, 100, 200 or 300. */
    static int kohm(double i) { double k = at(i, I_A, OHM_K); int[] r = { 20, 50, 100, 200, 300 }; int b = 20; for (int x : r) if (Math.abs(Math.log(k / x)) < Math.abs(Math.log(k / b))) b = x; return b; }
    private static double at(double x, double[] xs, double[] ys) {
        if (x <= xs[0]) return ys[0]; for (int k = 1; k < xs.length; k++) if (x <= xs[k]) return ys[k - 1] + (ys[k] - ys[k - 1]) * (x - xs[k - 1]) / (xs[k] - xs[k - 1]); return ys[ys.length - 1];
    }

    static String words(double i, double q, String strap) {
        switch (kind(i, q, strap)) {
            case GOOD: return "good contact"; case UNDER_10K: return "under 10 k\u03a9"; case ABOUT: return "about " + kohm(i) + " k\u03a9"; case DRY: return "dry"; case WEAK: return "weaker"; case NONE: return "no contact"; default: return "";
        }
    }
    /** One short line; "" when there is nothing to say. */
    static String line(double i, double q, String strap) {
        switch (kind(i, q, strap)) {
            case GOOD: return "Contact: good (rough estimate)."; case UNDER_10K: return "Contact: good, under about 10 k\u03a9 (rough estimate)."; case ABOUT: return "Contact: about " + kohm(i) + " k\u03a9 (rough estimate).";
            case DRY: return "Contact: dry. A gel pad or a damp fingertip helps."; case WEAK: return "Contact: weaker than usual for this strap (rough estimate). Press a little more firmly."; case NONE: return "Contact: none."; default: return "";
        }
    }
    static String line(double[] iq, String strap) { return iq == null || iq.length < 2 ? "" : line(iq[0], iq[1], strap); }

    /** {I, Q} of one R16 frame: the middle of its (10 or) 11 pairs; {NaN, NaN} when it has none. */
    static double[] of(byte[] f) {
        int n = f == null || f.length < 1579 ? 0 : f[1534] & 0xFF; if (n < 1 || n > 11) return new double[] { Double.NaN, Double.NaN };
        double[] a = new double[n], b = new double[n];
        for (int k = 0; k < n; k++) { a[k] = (short) ((f[1535 + 2 * k] & 0xFF) | f[1536 + 2 * k] << 8); b[k] = (short) ((f[1557 + 2 * k] & 0xFF) | f[1558 + 2 * k] << 8); }
        return new double[] { CellStepFit.median(a), CellStepFit.median(b) };
    }
    /** {I, Q} of a run: the middle over its seconds. */
    static double[] of(List<byte[]> fr) {
        int m = 0; double[] a = new double[fr == null ? 0 : fr.size()], b = new double[a.length];
        for (int k = 0; k < a.length; k++) { double[] z = of(fr.get(k)); if (!Double.isNaN(z[0])) { a[m] = z[0]; b[m++] = z[1]; } }
        return m == 0 ? new double[] { Double.NaN, Double.NaN } : new double[] { CellStepFit.median(java.util.Arrays.copyOf(a, m)), CellStepFit.median(java.util.Arrays.copyOf(b, m)) };
    }
}
