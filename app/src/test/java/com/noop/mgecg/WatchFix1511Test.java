package com.noop.mgecg;

// FILE VERSION 0.151.1 (23 Dec 2026): (WATCHFIX) NEW. The pulse watch saves whole windows only and looks back to its last checked record. Synthetic R18 frames only.

import java.util.*;

public final class WatchFix1511Test {
    private WatchFix1511Test() {}

    /** Still seconds from t0; irregular beats in [a, b). */
    static List<byte[]> make(long t0, int secs, long a, long b) {
        Random q = new Random(7); List<byte[]> o = new ArrayList<>(); double acc = 0; int iv = 900;
        for (int s = 0; s < secs; s++) {
            long t = t0 + s; List<Integer> rr = new ArrayList<>(); acc += 1000;
            while (acc >= iv) { rr.add(iv); acc -= iv; iv = t >= a && t < b ? (int) Math.max(450, Math.min(1500, 900 * (1 + 0.22 * q.nextGaussian()))) : 900; }
            int[] r = new int[rr.size()]; for (int k = 0; k < r.length; k++) r[k] = rr.get(k);
            o.add(IrwConfirm148Test.frame(t, 2, 67, r, 0, 40));
        }
        return o;
    }
    static List<byte[]> cut(List<byte[]> all, long from, long to) { List<byte[]> o = new ArrayList<>(); for (byte[] f : all) { long t = R18Codec.ts(f); if (t >= from && t < to) o.add(f); } return o; }

    public static void main(String[] x) throws Exception {
        T.suite("WatchFix1511Test");
        long now = 1_800_000_000L - 1_800_000_000L % 300 + 130, H = 3600L;
        T.eq("checked a minute ago: 6 hours back on a whole 5 minutes", (now - 6 * H) / 300 * 300, IrregularWatch.checkFrom(now, now - 60));
        T.eq("last record 11 hours old: from ten minutes before it", (now - 11 * H - 600) / 300 * 300, IrregularWatch.checkFrom(now, now - 11 * H));
        T.eq("last record 5 days old: 48 hours at most", (now - 48 * H) / 300 * 300, IrregularWatch.checkFrom(now, now - 120 * H));
        T.eq("nothing checked yet: 48 hours", (now - 48 * H) / 300 * 300, IrregularWatch.checkFrom(now, 0));

        long t0 = 1_800_000_000L - 1_800_000_000L % 300; int N = 10 * 3600; long a = t0 + 3600, b = a + 3600;
        List<byte[]> all = make(t0, N, a, b);
        TreeMap<Long, Integer> truth = new TreeMap<>(), oldT = new TreeMap<>(), newT = new TreeMap<>();
        IrregularWatch.awakeToo = true;
        for (IrregularWatch.Win w : IrregularWatch.windows(all)) truth.put(w.start, IrregularWatch.flagsOf(w));
        long last = 0;
        for (long t = t0 + 500; t <= t0 + N; t += 300) {      // a sync every 5 minutes, 200 s into a window
            for (IrregularWatch.Win w : IrregularWatch.windows(cut(all, t - 6 * H, t))) oldT.put(w.start, IrregularWatch.flagsOf(w));
            long from = IrregularWatch.checkFrom(t, last);
            for (IrregularWatch.Win w : IrregularWatch.whole(cut(all, from - 300, t), from, t)) newT.put(w.start, IrregularWatch.flagsOf(w));
            last = t - 1;
        }
        int irrT = 0, irrO = 0, irrN = 0; for (long k : truth.keySet()) { if (k > t0 + N - 600) continue; if ((truth.get(k) & 2) != 0) irrT++; if (oldT.containsKey(k) && (oldT.get(k) & 2) != 0) irrO++; if (newT.containsKey(k) && (newT.get(k) & 2) != 0) irrN++; }
        T.ok("the planted hour is seen (" + irrT + " irregular windows)", irrT >= 10);
        T.ok("the old way lost them after 6 hours (" + irrO + ")", irrO < irrT / 2);
        T.eq("the new way keeps every one", irrT, irrN);
        int diff = 0; for (long k : newT.keySet()) if (!newT.get(k).equals(truth.get(k))) diff++;
        T.eq("every stored window equals the one from the whole record", 0, diff);

        long t = t0 + N; long from = IrregularWatch.checkFrom(t, t0 + 1800);      // no sync for 9.5 hours
        long[] run = IrregularWatch.alertRun(IrregularWatch.whole(cut(all, from - 300, t), from, t));
        T.ok("a spell that arrives 8 hours late still makes an alert run", run[0] > a && run[0] <= b + 300);
        T.eq("the old 6-hour look-back never saw it", 0L, IrregularWatch.alertRun(IrregularWatch.windows(cut(all, t - 6 * H, t)))[0]);

        List<long[]> rows = new ArrayList<>(); rows.add(new long[] { 1000, 13 }); rows.add(new long[] { 1300, 5 }); rows.add(new long[] { 1600, 1 }); rows.add(new long[] { 100, 13 });
        int[] j = IrregularWatch.judged(rows, 900); T.ok("judged minutes: 5 asleep, 5 awake; unusable and older windows not counted", j[0] == 5 && j[1] == 5);
        T.ok("the words name both and what an ECG is for", IrregularWatch.judgedText(new int[] { 385, 60 }).startsWith(". Rhythm could be judged for 6 h 25 min asleep and 1 h awake."));
        // a suite that only calls T.done() ends with exit code 0 and hides its own failures from run_tests.sh (found on copy C, 23 Dec)
        for (java.io.File f : new java.io.File(UpdateCheckTest.SRC.replace("/main/", "/test/")).listFiles()) if (f.getName().endsWith("Test.java")) {
            String src = T.text(f.getPath()); if (!src.contains("System.exit(") && !src.contains("throw new")) T.ok(f.getName() + " can report a failure", false);
        }
        System.exit(T.done());
    }
}
