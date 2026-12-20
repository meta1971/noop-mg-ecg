package com.noop.mgecg;

// FILE VERSION 0.147.0 (19 Dec 2026): (TESTS-2) NEW. Tests owed after the 0.147.0 fix round that Fix147BTest / Fix147CTest / Merge147Test leave open (fixD_REPORT 'tests still owed'
//   FIX-B / FIX-C): LabMark's test-signal rule at its exact edges (RMSSD 2 ms, 30 pairs, 0, negative, unknown), rmssdOf (fewer than 3 beats, the 20 % median edge, the pair count),
//   the copy letter as written (case, spaces, unknown), the time rule winning over the test signal; Baseline.fromStored's NN-pair fallback for the test-signal rule (ecg-hrvn, else
//   clean-stretch beats - 1, else beats - 1) at 30 / 29 pairs; GuidedEcg.keptRr (SMOKE-1 F2) rule by rule: the 300-2000 ms range, +-20 % of the phase median, +-12 % of the local
//   median of the 9 around it, the neighbour rule, the ends, NaN input. HealthModel's trust rule R9 + C1, walking correction per copy, 24-h stats and LOCK_INFO are covered by
//   Fix147CTest (not repeated). Synthetic numbers only.

import java.util.HashMap;
import java.util.Map;
import java.util.TimeZone;

public final class Owed147BodyTest {
    private Owed147BodyTest() {}

    public static void main(String[] a) throws Exception {
        T.suite("Owed147BodyTest");
        labMark();
        pairs();
        kept();
        System.exit(T.done());
    }

    static void labMark() {
        T.ok("testSignal: RMSSD exactly 2 ms over exactly 30 pairs", LabMark.testSignal(2.0, 30));
        T.ok("testSignal: 2.000001 ms is over the limit", !LabMark.testSignal(2.000001, 30));
        T.ok("testSignal: 29.99 pairs is under the minimum", !LabMark.testSignal(1.0, 29.99));
        T.ok("testSignal: RMSSD 0 counts, a negative RMSSD does not", LabMark.testSignal(0.0, 30) && !LabMark.testSignal(-0.5, 40));
        T.ok("testSignal: NaN either way never", !LabMark.testSignal(Double.NaN, 30) && !LabMark.testSignal(1.0, Double.NaN));
        T.ok("the limits", LabMark.TEST_RMSSD_MS == 2.0 && LabMark.TEST_MIN_PAIRS == 30);
        T.eq("why(): the test-signal text names the HRV and the pairs", "test signal (HRV 2 ms over 30 beat pairs)", LabMark.why("A", 1797000000L, 2.0, 30));
        T.eq("why(): a time rule wins over the test signal", "3 Dec lab block", LabMark.why("A", 1796300000L, 1.0, 60));
        T.eq("why(): neither -> \"\"", "", LabMark.why("A", 1797000000L, 14.0, 60));
        T.eq("whyTime: the copy letter in lower case / with spaces is the same strap", "another person (15 Dec)|strap C before 21 Nov (earlier owner)", LabMark.whyTime(" b ", 1797367700L) + "|" + LabMark.whyTime("c", 1795000000L));
        T.ok("whyTime: an unknown copy (null / '' / 'H') takes the all-copy rules only", LabMark.whyTime(null, 1797367700L).isEmpty() && LabMark.whyTime("", 1795000000L).isEmpty() && LabMark.whyTime("H", 1795000000L).isEmpty() && "3 Dec lab block".equals(LabMark.whyTime(null, 1796300000L)));
        T.ok("whyTime: subject D is not an earlier-owner case and the earlier-owner rule ends at 21 Nov 00:00 UTC", LabMark.SUBJECT_D_FROM > LabMark.PREV_OWNER_TO && LabMark.PREV_OWNER_TO == 1795219200L);
        // rmssdOf
        T.ok("rmssdOf: fewer than 3 beats -> {NaN, 0}", Double.isNaN(LabMark.rmssdOf(new double[] { 0, 1000 })[0]) && LabMark.rmssdOf(new double[] { 0, 1000 })[1] == 0 && LabMark.rmssdOf(null)[1] == 0);
        double[] three = { 0, 1000, 2010 };
        T.ok("rmssdOf: 3 beats -> 1 pair, RMSSD 10", LabMark.rmssdOf(three)[1] == 1 && Math.abs(LabMark.rmssdOf(three)[0] - 10.0) < 1e-9);
        double[] b = beats(1000, 1000, 1000, 1200, 1000, 1000, 1000);
        double[] r = LabMark.rmssdOf(b);
        T.ok("rmssdOf: an interval exactly 20 % over the median is kept (pairs 6 of 6: RMSSD sqrt(2 x 200^2 / 6))", r[1] == 6 && Math.abs(r[0] - Math.sqrt(2 * 40000.0 / 6)) < 1e-9);
        double[] r2 = LabMark.rmssdOf(beats(1000, 1000, 1000, 1200.5, 1000, 1000, 1000));
        T.ok("rmssdOf: 20.05 % over -> both its pairs left out (4 of 6, RMSSD 0)", r2[1] == 4 && r2[0] == 0.0);
        double[] r3 = LabMark.rmssdOf(beats(1000, 1000, 1000, 800, 1000, 1000, 1000));
        T.ok("rmssdOf: exactly 20 % under is kept too", r3[1] == 6);
        T.ok("rmssdOf: no pair kept -> NaN, 0 pairs", Double.isNaN(LabMark.rmssdOf(beats(1000, 3000, 500))[0]) && LabMark.rmssdOf(beats(1000, 3000, 500))[1] == 0);
    }
    /** Beat times from intervals, starting at 0. */
    static double[] beats(double... rr) { double[] t = new double[rr.length + 1]; for (int i = 0; i < rr.length; i++) t[i + 1] = t[i] + rr[i]; return t; }

    static String excl(Map<String, String> meta, Map<String, Double> text) {
        Map<String, String> m = new HashMap<>(meta); m.put("ecg-grade", "A"); m.put("ecg-hr", "70"); m.put("ecg-hrv", "1");
        return Baseline.fromStored(1797000000L, TimeZone.getTimeZone("UTC"), new HashMap<String, String>(), m, text, "A", 0.06358).excl;
    }

    static void pairs() {
        Map<String, String> meta = new HashMap<>(); Map<String, Double> tx = new HashMap<>();
        meta.put("ecg-hrvn", "30"); T.ok("HRV 1 ms over ecg-hrvn 30 -> test signal", excl(meta, tx).startsWith("test signal (HRV 1 ms over 30 beat pairs)"));
        meta.put("ecg-hrvn", "29"); T.ok("ecg-hrvn 29 -> counts", excl(meta, tx).isEmpty());
        meta.clear(); tx.put("hbeats", 31.0); tx.put("beats", 10.0);
        T.ok("no ecg-hrvn: clean-stretch beats 31 - 1 = 30 pairs -> test signal (before the reading's beats)", excl(meta, tx).startsWith("test signal (HRV 1 ms over 30 beat pairs)"));
        tx.put("hbeats", 30.0); T.ok("clean-stretch beats 30 -> 29 pairs -> counts", excl(meta, tx).isEmpty());
        tx.clear(); tx.put("beats", 31.0); T.ok("no ecg-hrvn, no clean-stretch beats: beats 31 - 1 = 30 -> test signal", excl(meta, tx).startsWith("test signal"));
        tx.put("beats", 30.0); T.ok("beats 30 -> 29 pairs -> counts", excl(meta, tx).isEmpty());
        tx.put("hbeats", 1.0); tx.put("beats", 31.0); T.ok("clean-stretch beats 1 (not over 1) falls through to the beats", excl(meta, tx).startsWith("test signal"));
        meta.put("ecg-hrvn", "0.5"); tx.clear(); tx.put("beats", 31.0); T.ok("ecg-hrvn under 1 falls through too", excl(meta, tx).startsWith("test signal"));
        tx.clear(); meta.clear(); T.ok("no pair count at all -> no test-signal call", excl(meta, tx).isEmpty());
    }

    static double[] arr(int n, double v) { double[] x = new double[n]; java.util.Arrays.fill(x, v); return x; }
    static String nanAt(double[] k) { StringBuilder b = new StringBuilder(); for (int i = 0; i < k.length; i++) if (Double.isNaN(k[i])) b.append(b.length() > 0 ? "," : "").append(i); return b.toString(); }

    static void kept() {
        T.eq("keptRr: null / empty -> empty", "0/0", GuidedEcg.keptRr(null).length + "/" + GuidedEcg.keptRr(new double[0]).length);
        double[] x = arr(30, 1000);
        T.eq("keptRr: a steady phase keeps every interval", "", nanAt(GuidedEcg.keptRr(x)));
        // the range 300-2000 ms
        double[] lo = arr(30, 320); lo[10] = 300.0;
        T.eq("range: 300 ms kept (median 320)", "", nanAt(GuidedEcg.keptRr(lo)));
        lo[10] = 299.99; T.eq("range: 299.99 ms left out, with its neighbours", "9,10,11", nanAt(GuidedEcg.keptRr(lo)));
        double[] hi = arr(30, 1900); hi[10] = 2000.0;
        T.eq("range: 2000 ms kept (median 1900)", "", nanAt(GuidedEcg.keptRr(hi)));
        hi[10] = 2000.01; T.eq("range: 2000.01 ms left out, with its neighbours", "9,10,11", nanAt(GuidedEcg.keptRr(hi)));
        // +-20 % of the phase median (a block, so the local median follows it)
        double[] ph = arr(30, 1000); for (int i = 10; i < 20; i++) ph[i] = 1200;
        T.eq("phase median: a block exactly 20 % over the phase median (1000) is kept", "", nanAt(GuidedEcg.keptRr(ph)));
        for (int i = 10; i < 20; i++) ph[i] = 1200.5;
        double[] kp = GuidedEcg.keptRr(ph);
        T.ok("phase median: 20.05 % over -> the block and its two neighbours left out", "9,10,11,12,13,14,15,16,17,18,19,20".equals(nanAt(kp)));
        double[] pl = arr(30, 1000); for (int i = 10; i < 20; i++) pl[i] = 800;
        T.eq("phase median: a block exactly 20 % under is kept", "", nanAt(GuidedEcg.keptRr(pl)));
        double[] pr = arr(30, 1000); pr[0] = 250; pr[1] = 260; pr[2] = 270; pr[3] = 280; pr[4] = 290;
        T.ok("phase median from the in-range intervals only (5 under 300 do not pull it down): the rest kept", "0,1,2,3,4,5".equals(nanAt(GuidedEcg.keptRr(pr))));
        // +-12 % of the local median of the 9 around it
        double[] lc = arr(30, 1000); lc[10] = 1120;
        T.eq("local median: 12 % over kept", "", nanAt(GuidedEcg.keptRr(lc)));
        lc[10] = 1121; T.eq("local median: 12.1 % over left out, with its neighbours", "9,10,11", nanAt(GuidedEcg.keptRr(lc)));
        lc[10] = 880; T.eq("local median: 12 % under kept", "", nanAt(GuidedEcg.keptRr(lc)));
        lc[10] = 879; T.eq("local median: 12.1 % under left out", "9,10,11", nanAt(GuidedEcg.keptRr(lc)));
        double[] w9 = arr(30, 1000); for (int i = 10; i <= 14; i++) w9[i] = 1130;
        T.eq("local window of 9 (i - 4 .. i + 4): 5 of the 9 at 1130 -> 1130 is the local median, kept", "", nanAt(GuidedEcg.keptRr(w9)));
        double[] w8 = arr(30, 1000); for (int i = 10; i <= 13; i++) w8[i] = 1130;
        T.ok("local window of 9: 4 of the 9 at 1130 -> local median 1000 at index 10 -> it is left out (a 7-wide window would keep it)", Double.isNaN(GuidedEcg.keptRr(w8)[10]));
        // the neighbour rule and the ends
        double[] nb = arr(30, 1000); nb[10] = 1500;
        double[] kn = GuidedEcg.keptRr(nb);
        T.ok("neighbour rule: the ones next to a dropped interval go, the ones two away stay", Double.isNaN(kn[9]) && Double.isNaN(kn[11]) && kn[8] == 1000 && kn[12] == 1000);
        double[] e0 = arr(30, 1000); e0[0] = 1500; e0[29] = 1500;
        T.eq("ends: a dropped first / last interval takes only its one neighbour", "0,1,28,29", nanAt(GuidedEcg.keptRr(e0)));
        double[] nn = arr(30, 1000); nn[15] = Double.NaN;
        T.eq("NaN input = left out, with its neighbours", "14,15,16", nanAt(GuidedEcg.keptRr(nn)));
        T.eq("all out of range -> all NaN", 5, nanAt(GuidedEcg.keptRr(new double[] { 100, 200, 2500, 3000, 50 })).split(",").length);
        T.eq("keptRr keeps the values (not a copy of the median)", 1120.0, GuidedEcg.keptRr(lc0())[10]);
        T.eq("MIN_KEPT 10", 10, GuidedEcg.MIN_KEPT);
        T.ok("finite() drops NaN in order", java.util.Arrays.equals(new double[] { 1, 3 }, GuidedEcg.finite(new double[] { 1, Double.NaN, 3 })));
    }
    static double[] lc0() { double[] lc = arr(30, 1000); lc[10] = 1120; return lc; }
}
