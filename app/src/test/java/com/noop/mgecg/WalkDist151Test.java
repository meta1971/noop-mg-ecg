package com.noop.mgecg;

// FILE VERSION 0.151.0 (23 Dec 2026): (WALKDIST) the walked distance of WalkDist on simulated street walks (fixed seeds): a mile with a 60 s wait and 2 stops, standing still, leaps, a slow walk.

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class WalkDist151Test {
    private WalkDist151Test() {}

    /** Drift (sigma, memory in s) and white noise, m, once a second. */
    static double[][] noisy(List<double[]> p, Random r, double sig, double tau, double wh) {
        double a = Math.exp(-1 / tau), ex = r.nextGaussian() * sig, ey = r.nextGaussian() * sig; double[][] o = new double[p.size()][];
        for (int i = 0; i < o.length; i++) {
            if (i > 0) { double s = sig * Math.sqrt(1 - a * a); ex = a * ex + r.nextGaussian() * s; ey = a * ey + r.nextGaussian() * s; }
            o[i] = new double[] { p.get(i)[0] + ex + r.nextGaussian() * wh, p.get(i)[1] + ey + r.nextGaussian() * wh };
        }
        return o;
    }
    static double dist(double[][] p) { WalkDist w = new WalkDist(); for (int i = 0; i < p.length; i++) w.addXy(p[i][0], p[i][1], i); return w.meters(); }
    /** Streets: legs of 80 to 250 m, square turns, 1.75 m/s, a wait at the start and stops of 40 s. */
    static List<double[]> mile(Random r, int wait, int stops) {
        List<double[]> o = new ArrayList<>(); double x = 0, y = 0, h = 0, L = 0; for (int i = 0; i < wait; i++) o.add(new double[] { 0, 0 });
        int n = 0;
        while (L < 1609.344) {
            double leg = 80 + r.nextDouble() * 170;
            for (double d = 0; d < leg && L < 1609.344; d += 1.75) {
                x += 1.75 * Math.cos(h); y += 1.75 * Math.sin(h); L += 1.75; o.add(new double[] { x, y });
                if (n < stops && L > 1609.344 * (n + 1) / (stops + 1.0)) { n++; for (int i = 0; i < 40; i++) o.add(new double[] { x, y }); }
            }
            h += (r.nextBoolean() ? 1 : -1) * Math.PI / 2;
        }
        return o;
    }

    public static void main(String[] a) throws Exception {
        T.suite("WalkDist151Test");
        for (double[] q : new double[][] { { 0, 60, 0 }, { 1.5, 60, 0.3 }, { 3, 60, 0.5 } }) {
            double lo = 1e9, hi = -1e9, still = 0;
            for (int s = 0; s < 60; s++) {
                Random r = new Random(1000 + s);
                double e = dist(noisy(mile(r, 60, 2), r, q[0], q[1], q[2])) / 1609.344 * 100 - 100; lo = Math.min(lo, e); hi = Math.max(hi, e);
                List<double[]> st = new ArrayList<>(); for (int i = 0; i < 180; i++) st.add(new double[] { 0, 0 });
                still = Math.max(still, dist(noisy(st, r, q[0], q[1], q[2])));
            }
            T.ok(String.format(java.util.Locale.UK, "a mile, 60 s wait, 2 stops, GPS drift %.1f m: %+.1f to %+.1f %% (within 5)", q[0], lo, hi), lo > -5 && hi < 5);
            if (q[0] < 3) T.ok(String.format(java.util.Locale.UK, "standing 3 min, drift %.1f m: %.1f m at most (under 15)", q[0], still), still < 15);
            else System.out.println(String.format(java.util.Locale.UK, "     standing 3 min, drift %.1f m: %.1f m at most", q[0], still));
        }
        // a leap is left out, the walk goes on after it
        WalkDist w = new WalkDist(); for (int i = 0; i < 200; i++) { if (i == 100) w.addXy(1.5 * i, 90, i); else w.addXy(1.5 * i, 0, i); }
        T.near("one leap of 90 m: the walk's own length", 1.5 * (200 - 1 - 4), w.meters(), 8);
        // a slow stretch (0.3 m/s) counts: the rule before lost it and all that followed
        w = new WalkDist(); for (int i = 0; i < 600; i++) w.addXy(0.3 * i, 0, i); T.near("a slow stretch counts", 180, w.meters(), 3);
        // a gap of 60 s without fixes: bridged by a straight line
        w = new WalkDist(); for (int i = 0; i < 300; i++) if (i < 100 || i > 160) w.addXy(1.5 * i, 0, i); T.near("60 s without fixes", 448, w.meters(), 8);
        w = new WalkDist(); T.near("no fix: 0", 0, w.meters(), 0); w.add(Double.NaN, 0, 0); for (int i = 0; i < 4; i++) w.add(51.5, -0.1, i); T.near("4 fixes: 0", 0, w.meters(), 0);
        // degrees: 0.01 degree north = 1,111 m
        w = new WalkDist(); for (int i = 0; i <= 700; i++) w.add(51.5 + 0.01 * i / 700, -0.1, i); T.near("degrees north", 1111, w.meters(), 8);
        w = new WalkDist(); for (int i = 0; i <= 500; i++) w.add(51.5, -0.1 + 0.01 * i / 500, i); T.near("degrees east at 51.5 N", 693, w.meters(), 8);
        String s = T.text("app/src/main/java/com/noop/mgecg/Rockport.java");
        T.ok("Rockport uses it, behind the same 25 m accuracy rule", s.contains("l.getAccuracy() > 25f) return; gps = true;") && s.contains("meters = wd.meters();"));
        System.exit(T.done());
    }
}
