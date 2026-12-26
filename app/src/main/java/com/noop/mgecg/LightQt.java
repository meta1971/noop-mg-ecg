package com.noop.mgecg;

// FILE VERSION 0.155.0 (25 Dec 2026): (RVFIX) NEW. How long the heart's QT is at a given beat gap, for the light page 'Work and rest'. Nothing personal is written in the code: the rule is fitted on the phone.
//   OWN RULE: QT = a x (R-R in s) ^ b, a straight line through the logs of the stored readings (LightBodyRead.qtRule: grade A or B, rhythm Regular, at rest, one lead and one QT method), points far from the line left
//     out once. Needs MIN_N readings and rates that differ: the 95th of 100 gaps SPREAD x the 5th or more. b is held between B_LO and B_HI, the range seen between people.
//   GENERAL RULE, when that is not there: Fridericia's shape (b = 1/3) through the middle of the readings, or COMMON at 60 bpm with fewer than FEW of them. The page says which one it uses.
//   Pure arithmetic, no Android, no state (tested in Build155FTest).

import java.util.Arrays;
import java.util.Locale;

final class LightQt {
    private LightQt() {}

    static final int MIN_N = 40, FEW = 5; static final double SPREAD = 1.25, B_LO = 0.20, B_HI = 0.50, COMMON = 400;
    static final class Rule {
        final double a, b; final boolean own; final int n;      // a = QT in ms at 60 bpm; own = fitted slope; n = readings behind it
        Rule(double a, double b, boolean own, int n) { this.a = a; this.b = b; this.own = own; this.n = n; }
        double qt(double rrS) { return a * Math.pow(rrS, b); }
        String text() { return a + "," + b + "," + (own ? 1 : 0) + "," + n; }
    }
    /** A kept rule; null when the text is not one. */
    static Rule of(String t) { try { String[] p = t.trim().split(","); Rule r = new Rule(Double.parseDouble(p[0]), Double.parseDouble(p[1]), p[2].equals("1"), Integer.parseInt(p[3])); return r.a > 200 && r.a < 700 && r.b >= B_LO && r.b <= B_HI ? r : null; } catch (RuntimeException e) { return null; } }

    /** rr in s, qt in ms, one pair a reading. */
    static Rule fit(double[] rr, double[] qt) {
        double[] x = new double[rr.length], y = new double[rr.length]; int n = 0; for (int i = 0; i < rr.length; i++) if (rr[i] > 0.4 && rr[i] < 1.7 && qt[i] > 250 && qt[i] < 600) { x[n] = Math.log(rr[i]); y[n++] = Math.log(qt[i]); }
        x = Arrays.copyOf(x, n); y = Arrays.copyOf(y, n); double[] s = x.clone(); Arrays.sort(s);
        if (n < MIN_N || s[(int) Math.round(0.95 * (n - 1))] - s[(int) Math.round(0.05 * (n - 1))] < Math.log(SPREAD)) return new Rule(n < FEW ? COMMON : Math.exp(level(x, y, 1 / 3.0)), 1 / 3.0, false, n < FEW ? 0 : n);
        double b = slope(x, y), l = level(x, y, b); double[] d = new double[n]; for (int i = 0; i < n; i++) d[i] = Math.abs(y[i] - l - b * x[i]); double cut = Math.max(0.01, 3 * 1.4826 * ProDsp.median(d));
        double[] u = new double[n], v = new double[n]; int k = 0; for (int i = 0; i < n; i++) if (d[i] <= cut) { u[k] = x[i]; v[k++] = y[i]; } u = Arrays.copyOf(u, k); v = Arrays.copyOf(v, k);
        b = Math.max(B_LO, Math.min(B_HI, slope(u, v))); return new Rule(Math.exp(level(u, v, b)), b, true, n);
    }
    private static double slope(double[] x, double[] y) { double mx = 0, my = 0, a = 0, c = 0; for (int i = 0; i < x.length; i++) { mx += x[i] / x.length; my += y[i] / x.length; } for (int i = 0; i < x.length; i++) { a += (x[i] - mx) * (y[i] - my); c += (x[i] - mx) * (x[i] - mx); } return c > 0 ? a / c : 1 / 3.0; }
    private static double level(double[] x, double[] y, double b) { double[] d = new double[x.length]; for (int i = 0; i < d.length; i++) d[i] = y[i] - b * x[i]; return ProDsp.median(d); }

    /** The sheet's sentence. */
    static String how(Rule r) {
        String s = "Not measured beat by beat: worked out from your heart rate of every second. ";
        if (r.own) return s + String.format(Locale.UK, "The QT comes from a rule fitted to %d of your own readings with a regular rhythm: %.0f ms at 60 bpm, times R-R in seconds to the power %.2f.", r.n, r.a, r.b);
        return s + (r.n > 0 ? String.format(Locale.UK, "The QT comes from a general rule (Fridericia) set to the middle of your readings, %.0f ms at 60 bpm.", r.a) : String.format(Locale.UK, "The QT comes from a general rule (Fridericia) and a common value, %.0f ms at 60 bpm, because you have too few readings with a QT.", r.a))
            + " A rule of your own needs " + MIN_N + " clear readings at slow and faster heart rates.";
    }
}
