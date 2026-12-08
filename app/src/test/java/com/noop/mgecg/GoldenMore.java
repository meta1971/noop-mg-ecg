package com.noop.mgecg;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.TimeZone;

/** The golden values of the heavier scenarios: the whole ECG analysis on synthetic readings, stress v3 on 14 synthetic days, the sleep stager on a synthetic night. */
final class GoldenMore {
    private GoldenMore() {}

    static void add() throws Exception {
        ecg(); stress(); stager();
    }

    // ------------------------------------------------------------------ the ECG analysis on three synthetic readings (strap frames; scalars only)
    static void ecg() throws Exception {
        Dump.arrays = false;
        String[] names = { "sinus", "inverted", "irregular" };
        for (int sc = 0; sc < 3; sc++) {
            List<byte[]> fr = sc == 0 ? SynthEcg.frames(3, 120, 920, 25, 1, 300, 1_790_000_000L, false)
                    : sc == 1 ? SynthEcg.frames(4, 120, 880, 30, -1, 400, 1_790_000_000L, false)
                    : SynthEcg.frames(6, 150, 0, 0, 1, 300, 1_790_000_000L, true);
            Dump.into("ecg." + names[sc], EcgR16Analyzer.analyse(fr), 1, "sqiReading", "sqi", "sqiSegQt");
        }
        Dump.arrays = true;
    }

    // ------------------------------------------------------------------ stress v3 on 14 synthetic days
    static void stress() {
        TimeZone utc = GoldenTest.UTC;
        long day0 = GoldenTest.DAY0;
        Random r = new Random(17);
        List<StressV3.Minute> ms = new ArrayList<>();
        List<long[]> nights = new ArrayList<>();
        for (int d = 13; d >= 0; d--) {
            long mid = day0 - d * 86400L;
            long bed = mid - 3600L, end = mid + 6 * 3600L + 1800L;
            nights.add(new long[]{ bed, end });
            boolean work = FatigueV2.workday(Math.floorDiv(mid, 86400L));
            for (int m = 0; m < 1440; m++) {
                long t = mid + m * 60L;
                if (d == 0 && t > day0 + 14 * 3600L) break;
                StressV3.Minute x = new StressV3.Minute();
                x.t = t; x.sec = 60; x.hrN = 60; x.gx = 0.10f; x.gy = 0.20f; x.gz = 0.97f; x.pairs = 40; x.dMed = 18f + (float) (4 * r.nextGaussian());
                boolean asleep = t >= bed + 3600L && t < end;
                int hour = m / 60;
                if (asleep) { x.awake = false; x.hr = (float) (52 + 2 * r.nextGaussian()); x.steps = 0; x.mot = 0f; }
                else {
                    x.awake = true; x.hr = (float) (72 + 3 * r.nextGaussian()); x.steps = 0; x.mot = (float) Math.max(0, 0.02 + 0.02 * r.nextGaussian());
                    boolean walk = (m % 60) < 6 && hour >= 7 && hour < 20;
                    boolean arm = work && hour >= 9 && hour < 16 && (m % 60) >= 20 && (m % 60) < 45;
                    if (walk) { x.steps = 95 + (int) (10 * r.nextDouble()); x.hr = (float) (104 + 4 * r.nextGaussian()); x.mot = 0.5f; }
                    else if (arm) { x.mot = (float) (0.30 + 0.05 * r.nextGaussian()); x.hr = (float) (84 + 3 * r.nextGaussian()); }
                    if (d == 0 && hour >= 10 && hour < 11 && !walk) x.hr = (float) (92 + 3 * r.nextGaussian());       // today: an hour of raised heart rate at rest
                }
                ms.add(x);
            }
        }
        long[][] nt = nights.toArray(new long[0][]);
        StressV3.Result R = StressV3.score(ms, day0 + 4 * 3600L, day0 + 14 * 3600L, 51.0, utc, nt);
        Dump.into("stress", R, 2, "all", "minutes");
        GoldenTest.put("stress.minutesToday", R.minutes.size()); GoldenTest.put("stress.minutesAll", R.all.size());
        for (int d = 0; d < R.days.size() && d < 15; d++) {
            GoldenTest.put("stress.dayMean" + d, StressV3.dayMean(R, R.days.get(d).dayStart));
        }
    }

    // ------------------------------------------------------------------ the sleep stager on one synthetic night (8 h)
    static void stager() {
        Random r = new Random(23);
        int n = 8 * 3600;
        long start = GoldenTest.DAY0 - 3600L;
        SleepStagerV3.Input in = new SleepStagerV3.Input();
        in.start = start; in.end = start + n;
        in.ts = new long[n]; in.hr = new double[n]; in.gx = new double[n]; in.gy = new double[n]; in.gz = new double[n]; in.state = new int[n]; in.skin = new double[n]; in.ambient = new double[n];
        double hrv = 0;
        List<Double> bt = new ArrayList<>(), rr = new ArrayList<>();
        double tb = start + 1.0;
        double gx = 0.1, gy = 0.2, gz = 0.97;
        for (int i = 0; i < n; i++) {
            in.ts[i] = start + i;
            double cyc = Math.sin(2 * Math.PI * i / 5400.0);                       // a 90-minute cycle
            double deep = i > 1800 && i < 12000 ? Math.max(0, cyc) : 0;
            double hr = 58 - 6 * deep + 3 * Math.max(0, -cyc) + 4 * Math.exp(-i / 1500.0) + 1.5 * r.nextGaussian();
            if (i > n - 1800) hr += (i - (n - 1800)) / 120.0;
            in.hr[i] = hr;
            boolean move = r.nextDouble() < (deep > 0.5 ? 0.0004 : 0.003);
            if (move) { gx = 0.1 + 0.3 * r.nextGaussian(); gy = 0.2 + 0.3 * r.nextGaussian(); gz = Math.sqrt(Math.max(0.05, 1 - gx * gx - gy * gy)); }
            in.gx[i] = gx; in.gy[i] = gy; in.gz[i] = gz;
            in.state[i] = i < 900 ? 1 : i > n - 600 ? 0 : 2;
            in.skin[i] = 33.5 + 0.8 * Math.sin(2 * Math.PI * i / 14400.0); in.ambient[i] = 19 + 0.01 * i / 600.0;
        }
        double t = tb; int idx = 0;
        while (t < start + n - 1) {
            int sec = (int) (t - start); double h = in.hr[Math.min(n - 1, sec)];
            hrv = 0.7 * hrv + 18 * r.nextGaussian() * Math.sqrt(1 - 0.49);
            double ibi = 60000.0 / h + hrv;
            bt.add(t); rr.add(ibi); t += ibi / 1000.0; idx++;
        }
        in.beatT = new double[bt.size()]; in.beatRr = new double[bt.size()];
        for (int i = 0; i < bt.size(); i++) { in.beatT[i] = bt.get(i); in.beatRr[i] = rr.get(i); }
        in.beatSource = "optical";
        SleepStagerV3.Result R = SleepStagerV3.stage(in);
        Dump.arrays = false;
        Dump.into("stager", R, 1, "post", "label", "segs", "flags");
        Dump.arrays = true;
        for (int k = 0; k < 4; k++) { GoldenTest.put("stager.stageSecs" + k, R.stageSecs[k]); GoldenTest.put("stager.pctOfSleep" + k, R.pctOfSleep[k]); }
        GoldenTest.put("stager.segs", R.segs.size());
        for (int i = 0; i < Math.min(12, R.segs.size()); i++) { SleepStagerV3.Seg s = R.segs.get(i); GoldenTest.put("stager.seg" + i + ".start", s.start - start); GoldenTest.put("stager.seg" + i + ".end", s.end - start); GoldenTest.put("stager.seg" + i + ".stage", s.stage); GoldenTest.put("stager.seg" + i + ".conf", s.conf); }
        int[] hist = new int[4]; for (int v : R.label) if (v >= 0 && v < 4) hist[v]++;
        for (int k = 0; k < 4; k++) GoldenTest.put("stager.labelCount" + k, hist[k]);
        GoldenTest.put("stager.flags", R.flags.size());
    }
}
