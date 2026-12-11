package com.noop.mgecg;

// FILE VERSION 0.130.0 (11 Dec 2026): (TRENDSSTALL) the Sleep pulse scatter is read off the main thread, in one query, and rhythm_win is created once per open database.

import java.util.Random;

/**
 * 7 Dec 20:29: the main thread waited 12.6 s in TrendsScreen.show -> TrendSeries.rhythm -> IrregularWatch.sleepScatter -> ensureTable (A748.3).
 * (1) IrregularWatch.scatterOf (the pure rule) gives the numbers of the old per-night read, for every night of a planted history (boundaries, overlaps, empty nights, under 6 windows).
 * (2) Source guards: no TrendSeries.rhythm( call outside a Runnable in TrendsScreen; the planted old form is caught (mutation check); rhythm() reads all nights with one call; ensureTable returns early.
 * Pure, synthetic; no database.
 */
public final class TrendsOffMainTest {
    private TrendsOffMainTest() {}

    /** The rule as it was written in 0.129.1 (one night, a plain scan over the rows): the reference the new code must equal. */
    static double[] reference(long[] st, int[] nr, int[] fl, int n, long from, long to) {
        java.util.ArrayList<Double> v = new java.util.ArrayList<Double>(); int irr = 0;
        for (int i = 0; i < n; i++) {
            if (st[i] < from || st[i] >= to) continue;
            int f = fl[i]; if ((f & 12) != 12) continue;
            v.add(nr[i] / 10.0); if ((f & 2) != 0) irr++;
        }
        if (v.size() < 6) return new double[] { Double.NaN, v.size(), irr };
        double[] a = new double[v.size()]; for (int i = 0; i < a.length; i++) a[i] = v.get(i);
        java.util.Arrays.sort(a);
        int m = a.length; double med = (m % 2 == 1) ? a[m / 2] : 0.5 * (a[m / 2 - 1] + a[m / 2]);
        return new double[] { med, v.size(), irr };
    }

    static boolean same(double[] a, double[] b) {
        if (a.length != b.length) return false;
        for (int i = 0; i < a.length; i++) {
            if (Double.isNaN(a[i]) != Double.isNaN(b[i])) return false;
            if (!Double.isNaN(a[i]) && Math.abs(a[i] - b[i]) > 1e-9) return false;
        }
        return true;
    }

    /** Source with comments removed and string / char contents blanked (braces and calls inside text can not fool the check). */
    static String code(String s) {
        StringBuilder o = new StringBuilder(s.length()); int i = 0, n = s.length();
        while (i < n) {
            char c = s.charAt(i);
            if (c == '/' && i + 1 < n && s.charAt(i + 1) == '/') { while (i < n && s.charAt(i) != '\n') i++; continue; }
            if (c == '/' && i + 1 < n && s.charAt(i + 1) == '*') { i += 2; while (i + 1 < n && !(s.charAt(i) == '*' && s.charAt(i + 1) == '/')) { if (s.charAt(i) == '\n') o.append('\n'); i++; } i += 2; continue; }
            if (c == '"' || c == '\'') {
                char q = c; o.append(q); i++;
                while (i < n && s.charAt(i) != q) { if (s.charAt(i) == '\\') i++; o.append(' '); i++; }
                o.append(q); i++; continue;
            }
            o.append(c); i++;
        }
        return o.toString();
    }

    /** Index of the '}' closing the '{' at open. */
    static int close(String s, int open) {
        int depth = 0;
        for (int i = open; i < s.length(); i++) { char c = s.charAt(i); if (c == '{') depth++; else if (c == '}') { depth--; if (depth == 0) return i; } }
        return -1;
    }

    /** Positions of every 'call' in src that are NOT inside a Runnable handed straight to a new Thread (the innermost 'new Runnable()' around the call must be preceded by 'new Thread('). A Runnable posted to the UI thread or kept for render runs ON the main thread and does not count. */
    static java.util.List<Integer> outsideRunnable(String src, String call) {
        String s = code(src); java.util.List<Integer> bad = new java.util.ArrayList<Integer>();
        for (int p = s.indexOf(call); p >= 0; p = s.indexOf(call, p + 1)) {
            int innermost = -1;
            for (int q = s.indexOf("new Runnable()"); q >= 0 && q < p; q = s.indexOf("new Runnable()", q + 1)) {
                int ob = s.indexOf('{', q); if (ob < 0 || ob > p) continue;
                int cb = close(s, ob); if (cb > p) innermost = q;      // later q = nested deeper
            }
            boolean onThread = innermost >= 0 && s.substring(0, innermost).replaceAll("\\s+$", "").endsWith("new Thread(");
            if (!onThread) bad.add(p);
        }
        return bad;
    }

    public static void main(String[] x) throws Exception {
        T.suite("TrendsOffMainTest");

        // ---- (1) the pure rule
        long[] st = new long[40]; int[] nr = new int[40], fl = new int[40];
        for (int i = 0; i < 40; i++) { st[i] = 1000 + 300L * i; nr[i] = 50 + 7 * i; fl[i] = 12; }
        double[] r = IrregularWatch.scatterOf(st, nr, fl, 40, 1000, 1000 + 300L * 5);      // rows 0-4: five usable windows
        T.ok("5 usable windows give NaN, count 5", Double.isNaN(r[0]) && r[1] == 5 && r[2] == 0);
        r = IrregularWatch.scatterOf(st, nr, fl, 40, 1000, 1000 + 300L * 6);                  // rows 0-5
        T.near("median of rows 0-5 is the mean of the two middle values", 0.5 * ((nr[2] + nr[3]) / 10.0), r[0], 1e-9);
        T.eq("6 windows counted", 6.0, r[1]);
        T.eq("a window that starts exactly at 'from' counts and one at 'to' does not (rows 0-5 = 6)", 6.0, IrregularWatch.scatterOf(st, nr, fl, 40, 1000, 1000 + 300L * 6)[1]);
        T.eq("one second later it does (row 6 at 'to' - 1 s + 1)", 7.0, IrregularWatch.scatterOf(st, nr, fl, 40, 1000, 1000 + 300L * 6 + 1)[1]);
        T.eq("'from' one second after a row start leaves that row out", 5.0, IrregularWatch.scatterOf(st, nr, fl, 40, 1001, 1000 + 300L * 6)[1]);
        fl[1] = 4; fl[2] = 8; fl[3] = 10;      // awake-only (4), usable-only-by-one-bit (8), 8 + 2 = bit 3 set, bit 2 clear: none of these is (f & 12) == 12
        r = IrregularWatch.scatterOf(st, nr, fl, 40, 1000, 1000 + 300L * 10);
        T.eq("flags that lack bit 2 or bit 3 are not usable", 7.0, r[1]);
        fl[4] = 14; fl[5] = 14;      // usable and irregular (bit 1)
        r = IrregularWatch.scatterOf(st, nr, fl, 40, 1000, 1000 + 300L * 10);
        T.eq("irregular windows counted (flags & 2)", 2.0, r[2]);
        T.ok("no rows gives NaN, 0, 0", same(IrregularWatch.scatterOf(new long[0], new int[0], new int[0], 0, 0, 99), new double[] { Double.NaN, 0, 0 }));
        T.ok("a range before every row gives NaN, 0", Double.isNaN(IrregularWatch.scatterOf(st, nr, fl, 40, 0, 500)[0]));
        T.ok("a range after every row gives NaN, 0", IrregularWatch.scatterOf(st, nr, fl, 40, 99999, 199999)[1] == 0);

        // the new pure rule equals the old scan on a planted history: 90 nights of 288 windows, random flags / values, overlapping and empty nights
        Random rnd = new Random(130);
        int N = 90 * 288; long[] S = new long[N]; int[] NR = new int[N], FL = new int[N];
        long t0 = 1790000000L;
        for (int i = 0; i < N; i++) { S[i] = t0 + 300L * i; NR[i] = rnd.nextInt(400); FL[i] = rnd.nextInt(5) == 0 ? rnd.nextInt(16) : 12 | (rnd.nextInt(6) == 0 ? 2 : 0); }
        int bad = 0, nan = 0, numeric = 0;
        for (int night = 0; night < 120; night++) {
            long from = t0 + 86400L * night - 7200 + rnd.nextInt(5000), len = 3600L * (6 + rnd.nextInt(5));      // nights beyond the data and overlapping neighbours included
            long to = from + len;
            double[] a = reference(S, NR, FL, N, from, to), b = IrregularWatch.scatterOf(S, NR, FL, N, from, to);
            if (!same(a, b)) bad++;
            if (Double.isNaN(a[0])) nan++; else numeric++;
        }
        T.eq("scatterOf equals the old per-night scan on 120 planted nights", 0, bad);
        T.ok("the planted nights hold both kinds (numbers and NaN)", nan > 0 && numeric > 50);
        // the very small and the very large ranges
        T.ok("one window range", same(reference(S, NR, FL, N, S[100], S[100] + 1), IrregularWatch.scatterOf(S, NR, FL, N, S[100], S[100] + 1)));
        T.ok("the whole history in one range", same(reference(S, NR, FL, N, 0, Long.MAX_VALUE), IrregularWatch.scatterOf(S, NR, FL, N, 0, Long.MAX_VALUE)));

        // ---- (2) source guards
        String ts = T.text("app/src/main/java/com/noop/mgecg/TrendsScreen.java");
        String call = "TrendSeries.rhythm(";
        T.ok("TrendsScreen still reads the rhythm series (the call exists)", code(ts).contains(call));
        T.eq("TrendsScreen: no TrendSeries.rhythm( outside a Runnable (the main thread)", 0, outsideRunnable(ts, call).size());
        T.ok("TrendsScreen: the rhythm thread is named trends-rhythm (in code, not the header) and posts its result to the UI thread", ts.contains("} }, \"trends-rhythm\").start();") && ts.contains("night.add(rsf)"));
        T.ok("TrendsScreen: the thread keeps the call's result (rs = TrendSeries.rhythm(a, d))", ts.contains("try { rs = TrendSeries.rhythm(a, d); } catch (Throwable ignored) { }"));
        T.ok("TrendsScreen: the screen is not left without the series when the thread finds none (render stays as it was)", ts.contains("if (rsf == null || rsf.size() < 1) return;"));
        // mutation checks: the 0.129.1 form (a direct call inside show) and a bare call in a helper are caught
        String old = "static void show(Activity a, HealthModel.Data d) { final List<TrendSeries.Series> night = TrendSeries.nights(d);\n"
                + "  try { TrendSeries.Series rs = TrendSeries.rhythm(a, d); if (rs != null && rs.size() >= 1) night.add(rs); } catch (Throwable ignored) { }\n"
                + "  new Thread(new Runnable() { @Override public void run() { int z = 1; } }).start(); }";
        T.eq("mutant: the 0.129.1 call inside show() is flagged", 1, outsideRunnable(old, call).size());
        String ok = "static void show() { new Thread(new Runnable() { @Override public void run() { try { TrendSeries.rhythm(a, d); } catch (Throwable t) { } } }).start(); }";
        T.eq("a call inside a Runnable handed to a new Thread is accepted", 0, outsideRunnable(ok, call).size());
        String inRender = "static void show() { render[0] = new Runnable() { @Override public void run() { try { TrendSeries.rhythm(a, d); } catch (Throwable ignored) { } } }; }";
        T.eq("mutant: a call inside a Runnable that runs on the main thread (render) is flagged", 1, outsideRunnable(inRender, call).size());
        String inUi = "static void show() { new Thread(new Runnable() { @Override public void run() { a.runOnUiThread(new Runnable() { @Override public void run() { TrendSeries.rhythm(a, d); } }); } }, \"x\").start(); }";
        T.eq("mutant: a call inside the runOnUiThread Runnable nested in a thread is flagged", 1, outsideRunnable(inUi, call).size());
        String after = "static void show() { new Thread(new Runnable() { @Override public void run() { int z = 2; } }).start(); TrendSeries.rhythm(a, d); }";
        T.eq("mutant: a call after a Runnable block closed is flagged", 1, outsideRunnable(after, call).size());
        String inComment = "static void show() { // TrendSeries.rhythm(a, d)\n String s = \"TrendSeries.rhythm(\"; }";
        T.eq("a call named only in a comment or a string is not a call", 0, outsideRunnable(inComment, call).size());

        String tse = T.text("app/src/main/java/com/noop/mgecg/TrendSeries.java"), tsc = code(tse);
        T.ok("TrendSeries.rhythm reads every night with one call (sleepScatterNights)", tsc.contains("IrregularWatch.sleepScatterNights("));
        T.ok("TrendSeries.rhythm has no per-night IrregularWatch.sleepScatter( call", !tsc.contains("IrregularWatch.sleepScatter("));
        String iw = code(T.text("app/src/main/java/com/noop/mgecg/IrregularWatch.java"));
        int ie = iw.indexOf("private static void ensureTable(SQLiteDatabase d) {"); int ib = ie < 0 ? -1 : iw.indexOf('{', ie); int ic = ib < 0 ? -1 : close(iw, ib);
        String body = ic < 0 ? "" : iw.substring(ib, ic);
        T.ok("ensureTable returns early on a database it has already run on", body.contains("if (ensuredFor == d) return;") && body.indexOf("if (ensuredFor == d) return;") < body.indexOf("execSQL") && body.indexOf("execSQL") < body.indexOf("ensuredFor = d;"));
        T.ok("sleepScatter is the one-night form of sleepScatterNights", iw.contains("return sleepScatterNights(c, new long[] { from }, new long[] { to })[0];"));
        // the other caller of rhythm() already runs on its own thread
        String tr = code(T.text("app/src/main/java/com/noop/mgecg/TrendsRing.java"));
        T.ok("TrendsRing.compute (the only other rhythm() caller) is started on the trends-ring thread", tr.contains("TrendSeries.rhythm(") && T.text("app/src/main/java/com/noop/mgecg/TrendsRing.java").contains("\"trends-ring\""));
        // no other main-thread caller of the scatter in the whole app
        java.io.File[] fs = T.repo("app/src/main/java/com/noop/mgecg").listFiles();
        int callers = 0; StringBuilder who = new StringBuilder();
        for (java.io.File f : fs) {
            if (!f.getName().endsWith(".java")) continue;
            String c = code(T.text("app/src/main/java/com/noop/mgecg/" + f.getName()));
            if (c.contains("TrendSeries.rhythm(") || c.contains("sleepScatter(")) { callers++; who.append(f.getName()).append(' '); }
        }
        T.eq("callers of rhythm() / sleepScatter() are exactly TrendsScreen, TrendsRing, IrregularWatch (sleepScatter itself) [" + who + "]", 3, callers);
        System.exit(T.done());
    }
}
