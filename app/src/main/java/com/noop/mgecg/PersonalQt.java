package com.noop.mgecg;

// FILE VERSION 0.101.0 (29 Nov 2026): NEW. Your own QT-RR line. Bazett and Fridericia assume the same heart-rate slope for everyone (QT grows with RR to the power 1/2 or 1/3); this fits the slope to YOUR readings,
// ln QT = a + b ln RR, and then asks the only question that matters for a correction: does the corrected value stay flat as your heart rate moves (smaller spread across your own readings). It says plainly when your
// readings do not cover enough heart rates to tell. Pure Java (no Android classes), so it is tested off the phone. Single lead, informal, not a diagnosis.

import java.util.Locale;

final class PersonalQt {
    private PersonalQt() {}

    static final int MIN_N = 8;
    static final double MIN_RR_RANGE_MS = 120.0, MAX_SE = 0.20;

    static final class Fit {
        int n; double b = Double.NaN, a = Double.NaN, seB = Double.NaN, r2 = Double.NaN, rrMin = Double.NaN, rrMax = Double.NaN;
        double qtAt1s = Double.NaN;                       // QT of your line at RR 1 s (60 bpm): your personal QTc
        double sdBazett = Double.NaN, sdFridericia = Double.NaN, sdPersonal = Double.NaN;      // spread (ms) of the corrected value across your readings
        boolean enough;                                   // enough readings over a wide enough range of heart rate for the slope to mean something
        String why = "";
    }

    static Fit fit(double[] qtMs, double[] rrMs) {
        Fit f = new Fit(); int n = 0; double[] x = new double[qtMs.length], y = new double[qtMs.length], q = new double[qtMs.length], r = new double[qtMs.length];
        for (int i = 0; i < qtMs.length; i++) if (qtMs[i] > 200 && qtMs[i] < 700 && rrMs[i] > 350 && rrMs[i] < 2000) { x[n] = Math.log(rrMs[i] / 1000.0); y[n] = Math.log(qtMs[i]); q[n] = qtMs[i]; r[n] = rrMs[i]; n++; }
        f.n = n; if (n < 3) { f.why = "Needs at least " + MIN_N + " readings with a QT; you have " + n + "."; return f; }
        double mx = 0, my = 0; for (int i = 0; i < n; i++) { mx += x[i]; my += y[i]; } mx /= n; my /= n;
        double sxx = 0, sxy = 0, syy = 0; for (int i = 0; i < n; i++) { sxx += (x[i] - mx) * (x[i] - mx); sxy += (x[i] - mx) * (y[i] - my); syy += (y[i] - my) * (y[i] - my); }
        f.rrMin = Double.MAX_VALUE; f.rrMax = -Double.MAX_VALUE; for (int i = 0; i < n; i++) { f.rrMin = Math.min(f.rrMin, r[i]); f.rrMax = Math.max(f.rrMax, r[i]); }
        if (sxx < 1e-12) { f.why = "All your readings have the same heart rate, so no slope can be fitted."; return f; }
        f.b = sxy / sxx; f.a = my - f.b * mx; double sse = 0; for (int i = 0; i < n; i++) { double e = y[i] - (f.a + f.b * x[i]); sse += e * e; }
        f.r2 = syy > 0 ? 1.0 - sse / syy : Double.NaN; f.seB = n > 2 ? Math.sqrt(sse / (n - 2) / sxx) : Double.NaN; f.qtAt1s = Math.exp(f.a);
        double[] cb = new double[n], cf = new double[n], cp = new double[n];
        for (int i = 0; i < n; i++) { double rs = r[i] / 1000.0; cb[i] = q[i] / Math.pow(rs, 0.5); cf[i] = q[i] / Math.pow(rs, 1.0 / 3.0); cp[i] = q[i] / Math.pow(rs, f.b); }
        f.sdBazett = sd(cb); f.sdFridericia = sd(cf); f.sdPersonal = sd(cp);
        if (n < MIN_N) f.why = "Needs at least " + MIN_N + " readings with a QT; you have " + n + ".";
        else if (f.rrMax - f.rrMin < MIN_RR_RANGE_MS) f.why = String.format(Locale.UK, "Your readings only span %.0f to %.0f bpm. Add readings after a walk or at a different time of day so the slope can be told.", 60000.0 / f.rrMax, 60000.0 / f.rrMin);
        else if (f.seB > MAX_SE) f.why = String.format(Locale.UK, "The slope is still uncertain (±%.2f). More readings across different heart rates will tighten it.", f.seB);
        else f.enough = true;
        return f;
    }

    private static double sd(double[] a) {
        int n = a.length; double m = 0; for (double v : a) m += v; m /= n; double s = 0; for (double v : a) s += (v - m) * (v - m); return Math.sqrt(s / (n - 1));
    }

    /** QT of the fitted line at an RR (ms). */
    static double qtAt(Fit f, double rrMs) { return Math.exp(f.a + f.b * Math.log(rrMs / 1000.0)); }

    static String say(Fit f) {
        if (f == null || Double.isNaN(f.b)) return f == null ? "" : f.why;
        StringBuilder s = new StringBuilder(String.format(Locale.UK, "Your QT follows RR to the power %.2f (±%.2f) on %d readings; Bazett assumes 0.50 and Fridericia 0.33. Your QT at 60 bpm is %.0f ms.", f.b, f.seB, f.n, f.qtAt1s));
        s.append(String.format(Locale.UK, " Spread of the corrected value across your readings: Bazett %.1f ms, Fridericia %.1f ms, your line %.1f ms.", f.sdBazett, f.sdFridericia, f.sdPersonal));
        if (!f.enough) s.append(' ').append(f.why);
        else if (f.sdPersonal < Math.min(f.sdBazett, f.sdFridericia) - 0.3) s.append(" Your own line stays flatter than either formula, so it is the better correction for you.");
        else s.append(" Your own line is no flatter than the usual formulas yet, so keep using Fridericia.");
        return s.toString();
    }
}
