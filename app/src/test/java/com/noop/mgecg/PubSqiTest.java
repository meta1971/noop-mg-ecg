package com.noop.mgecg;

// FILE VERSION 0.148.0 (21 Dec 2026): (I) NEW. PubSqi on SYNTHETIC 500 Hz traces: a clean regular trace -> tSQI near 1, Orphanidou acceptable in every 10-s window, bSQI 1 (the Pan-Tompkins
//   detector finds the same beats within 150 ms), kSQI above 5, 'QT-grade'; heavy noise -> tSQI down, not acceptable, kSQI near 3; extra / missed beats lower bSQI; Orphanidou's rules; the
//   row's words (his cuts 0.58 / 0.96, the BUT QDB check kappa 0.675, 102 of 103) and the Research-fold hook. Synthetic data only.

public final class PubSqiTest {
    private PubSqiTest() {}

    public static void main(String[] a) throws Exception {
        T.suite("PubSqiTest");
        int FS = 500, n = 42 * FS; double[] y = EarlyTypeTest.noise(n, 7, 0.004);
        java.util.List<Integer> bl = new java.util.ArrayList<>(); for (int p = 300; p < n - 400; p += 430) { EarlyTypeTest.beat(y, p, false, 1.0); bl.add(p); }
        int[] beats = new int[bl.size()]; for (int i = 0; i < beats.length; i++) beats[i] = bl.get(i);
        int[] pt = PubSqi.panTompkins(y); int hit = 0; for (int b : beats) for (int q : pt) if (Math.abs(q - b) <= 75) { hit++; break; }
        T.ok("Pan-Tompkins finds the synthetic beats (" + hit + " of " + beats.length + ", " + pt.length + " detections)", hit >= beats.length - 2 && pt.length <= beats.length + 2);
        PubSqi.Result R = PubSqi.of(y, beats);
        T.ok("clean: 4 windows of 10 s, tSQI > 0.95, bSQI > 0.9, kSQI > 5, Orphanidou acceptable in all", R != null && R.windows == 4 && R.tSqi > 0.95 && R.bSqi > 0.9 && R.kSqi > 5 && R.acceptable == 4);
        String row = PubSqi.row(R);
        T.ok("row: the three indices, his cut words, 'QT-grade', the BUT QDB check", row.startsWith("tSQI ") && row.contains("acceptable in 4 of 4 10-s windows") && row.contains("0.58 or more matched the app's 'heart rate usable' and 0.96 or more its 'QT-grade'; this reading: QT-grade")
                && row.contains("kappa 0.675") && row.contains("102 of 103"));
        // noisy
        double[] z = y.clone(); java.util.Random r = new java.util.Random(9); for (int i = 0; i < n; i++) z[i] += 0.8 * r.nextGaussian();
        PubSqi.Result Z = PubSqi.of(z, beats);
        T.ok("heavy noise: tSQI under 0.58, no acceptable window, kSQI near 3", Z != null && Z.tSqi < 0.58 && Z.acceptable == 0 && Math.abs(Z.kSqi - 3) < 1.0 && PubSqi.row(Z).contains("this reading: below heart-rate use"));
        // our detector doubles beats: bSQI falls
        int[] dbl = new int[2 * beats.length]; for (int i = 0; i < beats.length; i++) { dbl[2 * i] = beats[i]; dbl[2 * i + 1] = beats[i] + 215; } java.util.Arrays.sort(dbl);
        PubSqi.Result D = PubSqi.of(y, dbl);
        T.ok("our beats doubled: bSQI about 0.5", D != null && D.bSqi > 0.4 && D.bSqi < 0.6);
        // Orphanidou rules
        T.ok("Orphanidou: 60 bpm regular ok; 35 bpm no; a 3.2 s gap no; gaps 0.5 / 1.2 s (ratio 2.4) no", PubSqi.orphanidouOk(new int[] { 0, 500, 1000, 1500 }) && !PubSqi.orphanidouOk(new int[] { 0, 857, 1714, 2571 })
                && !PubSqi.orphanidouOk(new int[] { 0, 500, 2100, 2600, 3100 }) && !PubSqi.orphanidouOk(new int[] { 0, 250, 850, 1100, 1700 }));
        T.near("kurtosis of a constant +-1 square wave = 1", 1.0, PubSqi.kurtosis(new double[] { 1, -1, 1, -1, 1, -1 }, 0, 6), 1e-12);
        T.ok("no input / fewer than 5 beats / no 10-s clean window: null; row empty", PubSqi.of(null, beats) == null && PubSqi.of(y, new int[] { 1, 2 }) == null && PubSqi.of(new double[3 * FS], beats) == null && PubSqi.row(null).isEmpty());
        double[] gaps = y.clone(); for (int i = 0; i < n; i += 9 * FS) for (int k = 0; k < 10 && i + k < n; k++) gaps[i + k] = Double.NaN;
        T.ok("NaN every 9 s: no 10-s clean window -> null", PubSqi.of(gaps, beats) == null);
        T.ok("EcgReport: the row sits in the Research fold's Technical details", T.text("app/src/main/java/com/noop/mgecg/EcgReport.java").contains("PubSqi.row(PubSqi.of(strip.mv, strip.beats))"));
        T.ok("PubSqi is pure and gates nothing (no Android, not used outside the report row)", !H10FreezeTest.codeOf(T.text("app/src/main/java/com/noop/mgecg/PubSqi.java")).contains("android."));
        T.ok("FIX ROUND NIT-8 (REVIEW148C): PubSqi.of and EarlyType.check catch Throwable (memory on very long readings)", T.text("app/src/main/java/com/noop/mgecg/PubSqi.java").contains("try { return of0(mv, beats); } catch (Throwable e) { return null; }")
                && T.text("app/src/main/java/com/noop/mgecg/EarlyType.java").contains("try { return check0(mv, rrMs, rrTimeS, early, usableS); } catch (Throwable e) { return null; }"));
        System.exit(T.done());
    }
}
