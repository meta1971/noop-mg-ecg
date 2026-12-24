package com.noop.mgecg;

// FILE VERSION 0.151.1 (23 Dec 2026): (DATAFIX) NEW. Saved and shown results against the records: finished nights, heart rate at rest, own resting rate, failed pulls, the export's first day, H10 movement gaps. Synthetic data only.

import java.util.*;

public final class DataFix1511Test {
    private DataFix1511Test() {}
    static final String SRC = "app/src/main/java/com/noop/mgecg/";

    static byte[] rec(long t, int state, int hr, float dyn, int act) {
        byte[] f = IrwConfirm148Test.frame(t, state, hr, new int[] { 60000 / hr }, 0, 40); int v = Float.floatToIntBits(dyn);
        for (int k = 0; k < 4; k++) f[41 + k] = (byte) (v >> 8 * k);
        f[63] = (byte) act; return f;
    }
    static void fill(RestScan.Scan s, long from, long to, int state, int hr, float dyn, int act) { for (long t = from; t < to; t++) s.add(t, rec(t, state, hr, dyn, act)); }
    static AlertEngine.Result judge(RestScan.Held h, long now) { return AlertEngine.compute(new ArrayList<TodayModel.NightStat>(), now, new ArrayList<long[]>(), h); }

    public static void main(String[] x) throws Exception {
        T.suite("DataFix1511Test");
        TimeZone.setDefault(TimeZone.getTimeZone("Europe/London"));
        long N = 1_800_000_000L;

        // 1: 8 h of sleep, a sync every 30 minutes, a check every 10
        long bed = N, wake = N + 8 * 3600; int early = 0, clock = 0; long first = 0;
        for (long now = bed + 1800; now < wake + 7200; now += 600) {
            long newest = bed + (now - bed) / 1800 * 1800, sleep = Math.min(newest, wake);
            boolean d = RestScan.nightOver(now, newest, sleep);
            if (now < wake && d) early++;
            if (now < wake && now - sleep >= 1200) clock++;
            if (d && first == 0) first = now;
        }
        T.eq("asleep, a sync every 30 min: never finished", 0, early);
        T.ok("the phone's clock alone called it finished (" + clock + " times)", clock > 10);
        T.ok("finished with the first records 20 minutes after waking", first == wake + 1800);
        T.ok("no sync: finished 3 h after the last sleep second, not before", !RestScan.nightOver(N + 10800, N, N) && RestScan.nightOver(N + 10801, N, N));
        T.ok("no sleep stored: nothing finished", !RestScan.nightOver(N, N, 0));

        // 3: the scan
        T.eq("first look: 24 h", N - 86400, RestScan.from(0, N));
        T.eq("half an hour since the last check: three blocks", N - 1800, RestScan.from(N - 1800, N));
        T.eq("a part block is read whole", N - 1200, RestScan.from(N - 700, N));
        T.eq("three days: 24 h at most", N - 86400, RestScan.from(N - 3 * 86400, N));
        T.eq("a clock that went back: the last ten minutes", N - 600, RestScan.from(N + 50, N));
        RestScan.Scan s = new RestScan.Scan(N);
        fill(s, N - 3599, N - 1799, 1, 62, 0.01f, 0); fill(s, N - 1799, N + 1, 0, 95, 0.3f, 1); s.close();
        T.ok("quiet half an hour before a busy half hour is found", s.hr == 62 && s.ts == N - 1800 && s.quietBlocks == 3 && Double.isNaN(s.chk));
        RestScan.Held h = new RestScan.Held(); h.take(s, N + 60);
        AlertEngine.Result r = judge(h, N + 60);
        T.ok("shown as expected, with its time: " + r.rest.line, r.rest.tier == AlertEngine.GREEN && r.rest.line.contains("as expected: 62 bpm") && r.rest.line.contains("(to " + RestScan.clock(N - 1800, N) + ")"));
        RestScan.Scan b = new RestScan.Scan(N + 1800); fill(b, N + 1, N + 1801, 0, 95, 0.3f, 1); b.close(); h.take(b, N + 1900);
        r = judge(h, N + 1900);
        T.ok("nothing quiet: could not be checked, never as expected: " + r.rest.line, r.rest.tier == AlertEngine.NONE && r.rest.line.contains("could not be checked") && !r.rest.line.contains("as expected") && r.rest.line.contains("62 bpm"));
        T.ok("nothing at all: could not be checked, no number", judge(new RestScan.Held(), N).rest.line.equals("Heart rate at rest could not be checked: no quiet ten minutes in the newest records."));

        RestScan.Scan c = new RestScan.Scan(N);
        fill(c, N - 1799, N - 1199, 1, 126, 0.01f, 0); fill(c, N - 1199, N - 599, 0, 130, 0.3f, 1); fill(c, N - 599, N + 1, 1, 80, 0.01f, 0); c.close();
        h = new RestScan.Held(); h.take(c, N + 30); r = judge(h, N + 30);
        T.ok("126 bpm between two syncs raises the check though the newest is 80: " + r.rest.line, r.rest.tier == AlertEngine.CHECK && r.restHr == 126 && r.tier == AlertEngine.CHECK && r.rest.line.contains("126 bpm") && r.rest.line.contains("80 bpm"));
        h = RestScan.Held.of(h.text());
        T.ok("kept in text and back", h.hr == 80 && h.chk == 126 && h.seen == N && RestScan.Held.of("").seen == 0 && RestScan.Held.of("a,b,c,d,e,f,g").seen == 0);
        RestScan.Scan e = new RestScan.Scan(N + 2400); fill(e, N + 1801, N + 2401, 1, 78, 0.01f, 0); e.close(); h.take(e, N + 2400); r = judge(h, N + 2400);
        T.ok("half an hour later the newest rules, the earlier one is still named: " + r.rest.line, r.rest.tier == AlertEngine.GREEN && r.rest.line.contains("78 bpm over the last quiet ten minutes.") && r.rest.line.contains("Earlier") && r.rest.line.contains("126 bpm"));
        for (double[] q : new double[][] { { 39, 2 }, { 40, 1 }, { 44, 1 }, { 45, 0 }, { 99, 0 }, { 100, 1 }, { 119, 1 }, { 120, 2 } }) {
            AlertEngine.Result o = AlertEngine.compute(new ArrayList<TodayModel.NightStat>(), N, new ArrayList<long[]>(), q[0], N);
            RestScan.Held g = new RestScan.Held(); g.hr = q[0]; g.ts = g.found = N; AlertEngine.Result w = judge(g, N);
            T.ok("the old limits, line and ring at " + q[0], o.rest.tier == (int) q[1] && w.rest.tier == o.rest.tier && w.rest.raw == o.rest.raw && w.rest.line.equals(o.rest.line));
        }

        // 2: the day's own resting rate, whatever is used
        int n = 7200; long[] ts = new long[n]; int[] hr = new int[n], st = new int[n]; double[] dy = new double[n];
        for (int i = 0; i < n; i++) { ts[i] = N + i; hr[i] = 50 + i / 600; dy[i] = 0.005; }
        ActivityDetector.Params p = new ActivityDetector.Params(); p.age = 50; double own = ActivityDetector.analyse(ts, hr, dy, st, p).restHr;
        p.restHr = 66; ActivityDetector.Result ar = ActivityDetector.analyse(ts, hr, dy, st, p);
        T.ok("a baseline is used, the day's own is still worked out", ar.restHr == 66 && !ar.restEstimated && ar.restOwn == own && own > 49 && own < 55);
        T.ok("ten still minutes are not enough", Double.isNaN(ActivityDetector.analyse(Arrays.copyOf(ts, 600), Arrays.copyOf(hr, 600), Arrays.copyOf(dy, 600), null, p).restOwn));
        String as = T.text(SRC + "ActivityStore.java");
        T.ok("every finished day is remembered; the typed value still goes first", as.contains("if (out.newest >= out.dayEnd) rememberRest(c, dayStart, out.r.restOwn);") && as.contains("if (!Double.isNaN(s.restOverride)) p.restHr = s.restOverride;"));

        // 4: failed pulls
        PullRetry pr = new PullRetry(); long due = 30 * 60000L, M = 60000L, t0 = 100 * due;
        T.ok("nothing failed: free", pr.mayStart(t0, due) && pr.failed(3) == -1);
        pr.started(t0 - due, t0, 7);
        T.eq("another pull (not the logger's) failing changes nothing", -1L, pr.failed(8));
        T.eq("the logger's pull failed: the old time comes back", t0 - due, pr.failed(7));
        T.eq("counted once", -1L, pr.failed(7));
        T.ok("next try 5 minutes after the failed start", !pr.mayStart(t0 + 5 * M - 1, due) && pr.mayStart(t0 + 5 * M, due));
        pr.started(t0 - due, t0 + 5 * M, 9); pr.failed(9);
        T.ok("second failure: 10 minutes", !pr.mayStart(t0 + 14 * M, due) && pr.mayStart(t0 + 15 * M, due));
        long t = t0 + 15 * M; int tries = 0; for (long q = t; q < t + 24 * 60 * M; q += M) if (pr.mayStart(q, due)) { pr.started(t0 - due, q, 100 + tries); pr.failed(100 + tries); tries++; }
        T.ok("a day of failures: no more tries than the ordinary interval gives (" + tries + ")", tries <= 52);
        pr.started(t0, t + 1, 999); T.ok("a pull that did not fail frees the next", pr.mayStart(t + 2, due));
        pr.started(t0, t + due, 1000); pr.failed(1000); T.ok("and the wait starts at 5 minutes again", pr.mayStart(t + due + 5 * M, due));
        String ma = T.text(SRC + "MainActivity.java"); int cnt = 0; for (int i = ma.indexOf("pullFailed1511(\""); i >= 0; i = ma.indexOf("pullFailed1511(\"", i + 5)) cnt++;
        T.eq("the three failure paths put the time back", 3, cnt);

        // 6: the export's first day
        long since = 1_797_600_000L, d0 = DayLoad.exportDay0(since);      // 18 Dec 2026, 13:20 UTC
        T.ok("the day pass starts at that day's 04:00", d0 == TodayModel.dayStartOf(since) && d0 < since && since - d0 < 86400 && DayLoad.exportDay0(0) == 0);
        long up = d0 + 2 * 3600;
        DayLoad whole = new DayLoad(DayLoad.addNights(new ArrayList<double[]>(), stored(up), since), 170, "t"), cut = new DayLoad(new ArrayList<double[]>(), 170, "t");
        for (long q = d0; q < since + 3600; q++) { whole.add(q, 70, 0, 0, 0.01); if (q >= since) cut.add(q, 70, 0, 0, 0.01); }
        String[] a = whole.finish().get(0).split(","), k = cut.finish().get(0).split(",");
        T.eq("same day", k[2], a[2]);
        T.ok("the whole day is logged and counted from waking (" + a[5] + " h, before " + k[5] + ")", Double.parseDouble(a[5]) > Double.parseDouble(k[5]) + 5 && a[3].equals(String.valueOf(up)));
        List<double[]> hv = new ArrayList<>(); hv.add(new double[] { up + 60, 7 });
        T.eq("a night already in the table is not added twice", 1, DayLoad.addNights(hv, stored(up), since).size());
        T.eq("all data: nothing added", 0, DayLoad.addNights(new ArrayList<double[]>(), stored(up), 0).size());

        // 5
        DayLoad.Row row = new DayLoad.Row(); row.activeRule = "detector cache 1"; boolean stale = DayLoad.staleActive(row); row.activeRule = DayLoad.activeRule();
        T.ok("a row of an older Activity rule is read again, one of this rule is not", stale && !DayLoad.staleActive(row));
        T.ok("a day without records is not missing", T.text(SRC + "DayLoad.java").contains("&& !have.contains(day) && any(db, day, shift(day, 1))) n++;"));

        // 7
        H10Acc.Frame f = new H10Acc.Frame(); f.why = H10Acc.OK; f.n = 36; long step = 40_000_000L, last = 1_000_000_000_000L;
        f.tsNs = last + 36 * step; T.eq("frames that follow on", 0L, H10Acc.lostNs(last, f, 25));
        f.tsNs = last + 36 * step - 32_000_000L; T.eq("the H10's own clock (25.6 Hz) is no gap", 0L, H10Acc.lostNs(last, f, 25));
        f.tsNs = last + 72 * step; T.eq("one frame lost: 1.44 s", 36 * step, H10Acc.lostNs(last, f, 25));
        T.ok("first frame, clock back: 0", H10Acc.lostNs(0, f, 25) == 0 && H10Acc.lostNs(last * 2, f, 25) == 0);
        T.eq("words", ", 1 gap, about 1.4 s of samples lost", H10Acc.lostText(1, 36 * step)); T.eq("words, none", ", no samples lost", H10Acc.lostText(0, 0));
        System.exit(T.done());
    }
    static List<TodayModel.NightStat> stored(long up) { TodayModel.NightStat s = new TodayModel.NightStat(); s.bed = up - 7 * 3600; s.end = up; s.tstH = 6.5; List<TodayModel.NightStat> l = new ArrayList<>(); l.add(s); return l; }
}
