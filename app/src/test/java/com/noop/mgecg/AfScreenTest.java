package com.noop.mgecg;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The AF-like rhythm screen on SYNTHETIC beat series (fixed seeds): sinus (AR(1) round 1000 ms with a breathing swing), AF-like (random intervals), and the
 * rules about too few beats. Rule checks, not a clinical test: no real AF recording has been available (see AfScreen). Exact counts are in the golden tests.
 */
public final class AfScreenTest {
    private AfScreenTest() {}

    static double[] sinus(Random r, int n) {
        double[] rr = new double[n]; double x = 0;
        for (int i = 0; i < n; i++) { x = 0.85 * x + 12 * r.nextGaussian(); rr[i] = 1000 + x + 25 * Math.sin(2 * Math.PI * i / 4.5); }
        return rr;
    }

    static double[] af(Random r, int n) {
        double[] rr = new double[n];
        for (int i = 0; i < n; i++) rr[i] = Math.max(300, Math.min(1800, 750 * Math.exp(0.28 * r.nextGaussian())));
        return rr;
    }

    static AfScreen.Outcome run(double[] rr) { List<double[]> l = new ArrayList<>(); l.add(rr); return AfScreen.screen(l); }

    public static void main(String[] a) {
        T.suite("AfScreenTest");
        T.eq("full window is 128 beats", 128, AfScreen.WINDOW);
        T.eq("shortest window 40 clean beats (0.103.0)", 40, AfScreen.MIN_WINDOW);

        Random r = new Random(11);
        int sinusFlag = 0, sinusNot = 0, afFlag = 0, n = 100;
        for (int i = 0; i < n; i++) {
            AfScreen.Outcome s = run(sinus(r, 150));
            if (s.state == AfScreen.AF_LIKE) sinusFlag++;
            if (s.state == AfScreen.NOT_AF_LIKE) sinusNot++;
            if (run(af(r, 150)).state == AfScreen.AF_LIKE) afFlag++;
        }
        T.eq("sinus series flagged AF-like (of " + n + ")", 0, sinusFlag);
        T.ok("sinus series called not AF-like: " + sinusNot + " of " + n, sinusNot >= 90);
        T.ok("irregular series flagged AF-like: " + afFlag + " of " + n, afFlag >= 45);

        // 128-beat window needs both 40-beat halves to agree; a verdict window is reported
        AfScreen.Outcome o = run(af(new Random(5), 200));
        T.ok("window used is 128 with 200 irregular beats", o.window == 128 && o.dash != null && o.dash.length == 7);
        // short series
        for (int len : new int[]{10, 30, 39}) T.eq("only " + len + " beats: inconclusive", AfScreen.INCONCLUSIVE, run(sinus(new Random(3), len)).state);
        T.eq("no intervals: inconclusive, with a reason", true, run(new double[0]).why.length() > 0 && run(new double[0]).state == AfScreen.INCONCLUSIVE);
        T.eq("empty run list does not crash", AfScreen.INCONCLUSIVE, AfScreen.screen(new ArrayList<double[]>()).state);
        // deterministic
        double[] s1 = sinus(new Random(9), 160);
        T.eq("same series, same state", run(s1).state, run(s1.clone()).state);
        // a constant 60 bpm series is regular, never AF-like
        double[] flat = new double[140]; for (int i = 0; i < flat.length; i++) flat[i] = 1000;
        T.ok("a perfectly regular series is never AF-like", run(flat).state != AfScreen.AF_LIKE);
        // dash() on the same window is stable and bounded
        double[] d = AfScreen.dash(sinus(new Random(2), 128));
        T.ok("dash: nRMSSD of a sinus window under 0.05: " + d[0], d[0] < 0.05);
        System.exit(T.done());
    }
}
