package com.noop.mgecg;

// FILE VERSION 0.155.0 (25 Dec 2026): (LIGHTECG) NEW. The rule behind 'The beat clock': the hour of a reading from the shape of its averaged beat. It is worked out ON THE PHONE from the readings stored there, never shipped:
//   ridge regression, hour = middle + sum of w x (beat / its top - average), on N points of OwnBeat's grid, every part of the day counting alike. The guess shown for a reading always comes from a fit that has not seen that
//   reading's day, so all guesses and the miss made of them are fair. Hours run from 4 to 28 (28 = 04:00). Pure Java, no state; 80 days take well under a second.

import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

final class LightClock {
    private LightClock() {}

    static final int FROM = 35, STEP = 3, P = 39;      // -160 to +296 ms from the spike
    static final double LAMBDA = 1.0;
    static final int MIN_READ = 60, MIN_DAYS = 20, MIN_EARLY = 8, MIN_LATE = 8;

    /** guess = the hour (0 to 24) of each reading from the other days; err, base = middle miss (h) of the rule and of always saying the middle hour; corr = guess against hour; early = the same for readings before 14:00. */
    static final class Fit { double[] guess; double err, base, errEarly, baseEarly, corr; int n, days, early; }

    static double run(double hour) { return hour < 4 ? hour + 24 : hour; }
    /** The shape: the points over the beat's top; null without a top. */
    static double[] shape(double[] g) { double top = 0; for (double v : g) top = Math.max(top, v); if (!(top > 0)) return null; double[] x = new double[P]; for (int k = 0; k < P; k++) { x[k] = g[FROM + k * STEP] / top; if (Double.isNaN(x[k])) return null; } return x; }

    /** What is still missing, "" = enough. */
    static String more(double[] hour, long[] day) {
        TreeSet<Long> d = new TreeSet<>(); int e = 0, l = 0; for (int i = 0; i < hour.length; i++) { d.add(day[i]); double h = run(hour[i]); if (h < 14) e++; else if (h >= 17) l++; }
        List<String> m = new ArrayList<>(); if (hour.length < MIN_READ) m.add(LightEcg.count(MIN_READ - hour.length, "reading")); if (d.size() < MIN_DAYS) m.add(LightEcg.count(MIN_DAYS - d.size(), "day")); if (e < MIN_EARLY) m.add((MIN_EARLY - e) + " before 14:00"); if (l < MIN_LATE) m.add((MIN_LATE - l) + " after 17:00");
        return m.isEmpty() ? "" : "This page learns the time of day from the shape of your beat. It still needs " + LightLeads.names(m) + (m.size() == 1 && hour.length >= MIN_READ && d.size() >= MIN_DAYS ? ", as clear readings at rest." : ", clear and at rest.");
    }

    /** Null when there is not enough (more says what), or stop says so. */
    static Fit fit(double[][] x, double[] hour, long[] day, NightChest.Stop stop) {
        int n = x.length; if (n == 0 || !more(hour, day).isEmpty()) return null; double[] y = new double[n], w = new double[n]; for (int i = 0; i < n; i++) y[i] = run(hour[i]);
        TreeSet<Long> ds = new TreeSet<>(); for (long d : day) ds.add(d); double[] g = new double[n];
        for (long d : ds) {
            if (stop != null && stop.stop()) return null; List<Integer> in = new ArrayList<>(); for (int i = 0; i < n; i++) if (day[i] != d) in.add(i); double sw = 0, ym = 0;
            for (int i : in) { int c = 0; for (int j : in) if (Math.abs(y[i] - y[j]) < 1.5) c++; w[i] = 1.0 / c; sw += w[i]; } for (int i : in) { w[i] /= sw; ym += w[i] * y[i]; }
            double[] mu = new double[P], sd = new double[P]; for (int i : in) for (int k = 0; k < P; k++) mu[k] += x[i][k] / in.size(); for (int i : in) for (int k = 0; k < P; k++) sd[k] += (x[i][k] - mu[k]) * (x[i][k] - mu[k]) / in.size(); for (int k = 0; k < P; k++) sd[k] = Math.sqrt(sd[k]) + 1e-6;
            double[][] a = new double[P][P + 1]; double[] z = new double[P]; for (int i : in) { for (int k = 0; k < P; k++) z[k] = (x[i][k] - mu[k]) / sd[k]; for (int k = 0; k < P; k++) { double q = w[i] * z[k]; for (int m = k; m < P; m++) a[k][m] += q * z[m]; a[k][P] += q * (y[i] - ym); } }
            for (int k = 0; k < P; k++) { a[k][k] += LAMBDA; for (int m = 0; m < k; m++) a[k][m] = a[m][k]; } double[] c = solve(a);
            for (int i = 0; i < n; i++) if (day[i] == d) { double h = ym; for (int k = 0; k < P; k++) h += c[k] * (x[i][k] - mu[k]) / sd[k]; g[i] = Math.max(4, Math.min(28, h)); }
        }
        Fit f = new Fit(); f.guess = g; f.corr = ProDsp.corr(g, y); f.n = n; f.days = ds.size(); List<Double> all = new ArrayList<>(), e = new ArrayList<>(), b = new ArrayList<>(), ee = new ArrayList<>(), be = new ArrayList<>(); for (double v : y) all.add(v); double mid = LightBeats.med(all);
        for (int i = 0; i < n; i++) { double q = LightEcg.apart(g[i], y[i]), r = LightEcg.apart(mid, y[i]); e.add(q); b.add(r); if (y[i] < 14) { ee.add(q); be.add(r); } g[i] %= 24; } f.early = ee.size(); f.err = LightBeats.med(e); f.base = LightBeats.med(b); f.errEarly = LightBeats.med(ee); f.baseEarly = LightBeats.med(be); return f;
    }
    /** Gauss, the matrix is positive definite (LAMBDA on its diagonal). */
    static double[] solve(double[][] a) { int n = a.length; for (int c = 0; c < n; c++) for (int r = c + 1; r < n; r++) { double f = a[r][c] / a[c][c]; if (f != 0) for (int k = c; k <= n; k++) a[r][k] -= f * a[c][k]; } double[] x = new double[n]; for (int r = n - 1; r >= 0; r--) { double s = a[r][n]; for (int k = r + 1; k < n; k++) s -= a[r][k] * x[k]; x[r] = s / a[r][r]; } return x; }
}
