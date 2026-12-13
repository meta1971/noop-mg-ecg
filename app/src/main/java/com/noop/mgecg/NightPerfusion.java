package com.noop.mgecg;

// FILE VERSION 0.122.0 (7 Dec 2026): (B122-N2) NEW. The night's pulse-wave snapshots (the strap's R26 runs, DayLog.pulseSnapshots) on the Rest page in Research mode: the line
//   'Pulse-wave snapshots: N · perfusion vs usual: 94 %' and a small chart (each run's perfusion index as % of your usual; of the night's own median until USUAL_NIGHTS earlier
//   nights have snapshots), shown only when the night has MIN_RUNS or more usable runs. Usual = the median of the earlier nights' median perfusion index (up to MAX_EARLIER
//   nights inside the day log's 30 days of r26, each night = a sleep cluster with MIN_RUNS or more runs that have a perfusion index). The day log is read on its own thread
//   ('night-pulse'); each night's result is kept in memory, keyed by its r26 row count. SL12: the R26 perfusion index is a RELATIVE signal (against your own nights), not an
//   absolute perfusion; nothing here is validated against a reference. Research only.

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

final class NightPerfusion {
    private NightPerfusion() {}

    /** Usable runs (PulseWave.night: quality >= PulseWave.QUALITY_MIN) a night needs before the line and chart show. */
    static final int MIN_RUNS = 3;
    /** Earlier nights with a median perfusion index that 'usual' needs. */
    static final int USUAL_NIGHTS = 3;
    /** Earlier nights read for 'usual' (newest first). */
    static final int MAX_EARLIER = 14;

    static final class Result {
        int runs;                                  // usable snapshots in the night
        int piRuns;                                // of them with a perfusion index
        double nightPi = Double.NaN;               // median perfusion index of the night's runs, %
        double usualPi = Double.NaN;               // median of the earlier nights' medians, %
        int usualNights;                           // earlier nights behind usualPi
        double pctOfUsual = Double.NaN;            // nightPi as % of usualPi
        boolean vsUsual;                           // pct[] is % of usual (else % of the night's own median)
        long[] t = new long[0];                    // chart: run start (strap seconds)
        double[] pct = new double[0];              // chart: that run's perfusion index, % of usual or of the night's median
    }

    private static boolean fin(double v) { return !Double.isNaN(v) && !Double.isInfinite(v); }

    static double median(List<Double> v) {
        if (v == null || v.isEmpty()) return Double.NaN;
        List<Double> s = new ArrayList<Double>(v); Collections.sort(s);
        int n = s.size();
        return n % 2 == 1 ? s.get(n / 2) : 0.5 * (s.get(n / 2 - 1) + s.get(n / 2));
    }

    /** The median perfusion index of a night's snapshots (NaN with fewer than MIN_RUNS that have one). */
    static double nightMedian(List<PulseWave.Snapshot> sn) {
        List<Double> p = new ArrayList<Double>();
        if (sn != null) for (PulseWave.Snapshot s : sn) if (fin(s.pi) && s.pi > 0) p.add(s.pi);
        return p.size() >= MIN_RUNS ? median(p) : Double.NaN;
    }

    /** Pure: the night's snapshots (oldest first) against the earlier nights' medians (NaN entries ignored). */
    static Result of(List<PulseWave.Snapshot> night, List<Double> earlierMedians) {
        Result r = new Result();
        if (night == null) return r;
        r.runs = night.size();
        List<Double> p = new ArrayList<Double>();
        for (PulseWave.Snapshot s : night) if (fin(s.pi) && s.pi > 0) p.add(s.pi);
        r.piRuns = p.size();
        r.nightPi = p.size() >= MIN_RUNS ? median(p) : Double.NaN;
        List<Double> e = new ArrayList<Double>();
        if (earlierMedians != null) for (Double d : earlierMedians) if (d != null && fin(d) && d > 0) e.add(d);
        r.usualNights = e.size();
        r.usualPi = e.size() >= USUAL_NIGHTS ? median(e) : Double.NaN;
        if (fin(r.nightPi) && fin(r.usualPi)) r.pctOfUsual = 100.0 * r.nightPi / r.usualPi;
        r.vsUsual = fin(r.usualPi);
        double ref = r.vsUsual ? r.usualPi : r.nightPi;
        List<long[]> tt = new ArrayList<long[]>(); List<Double> pp = new ArrayList<Double>();
        if (fin(ref) && ref > 0) for (PulseWave.Snapshot s : night) if (fin(s.pi) && s.pi > 0) { tt.add(new long[] {s.time}); pp.add(100.0 * s.pi / ref); }
        r.t = new long[tt.size()]; r.pct = new double[pp.size()];
        for (int i = 0; i < r.t.length; i++) { r.t[i] = tt.get(i)[0]; r.pct[i] = pp.get(i); }
        return r;
    }

    /** 'Pulse-wave snapshots: 24 · perfusion vs usual: 94 %' (or why there is no comparison); null when the night has fewer than MIN_RUNS runs (nothing is shown). */
    static String line(Result r) {
        if (r == null || r.runs < MIN_RUNS) return null;
        StringBuilder b = new StringBuilder("Pulse-wave snapshots: ").append(r.runs).append(" · perfusion vs usual: ");
        if (fin(r.pctOfUsual)) b.append(String.format(Locale.UK, "%.0f %%", r.pctOfUsual));
        else if (!fin(r.nightPi)) b.append("no perfusion index (").append(r.piRuns).append(" of ").append(r.runs).append(" runs have one; ").append(MIN_RUNS).append(" needed)");
        else b.append("needs ").append(USUAL_NIGHTS).append(" earlier nights with snapshots (").append(r.usualNights).append(" so far)");
        return b.toString();
    }

    /** The note under the chart. */
    static String note(Result r) {
        return "Each dot is one pulse-wave snapshot of the night (the strap's 25 Hz green pulse, about 40 s): its perfusion index as % of "
                + (r != null && r.vsUsual ? "your usual (the median of your last " + r.usualNights + " nights with snapshots)" : "this night's own median")
                + ". Lower = less blood pulsing at the wrist (cooler hands, REM, arousals). A relative signal from one wrist sensor, not validated: compare nights, do not read it as a measurement.";
    }

    // ------------------------------------------------------------------ the day log (worker thread)
    private static final Map<String, Object[]> CACHE = new HashMap<String, Object[]>();

    private static long r26Count(SQLiteDatabase db, long from, long to) {
        Cursor q = db.rawQuery("SELECT COUNT(*) FROM r26 WHERE ts >= ? AND ts < ?", new String[] {String.valueOf(from), String.valueOf(to)});
        try { return q.moveToFirst() ? q.getLong(0) : 0L; } finally { q.close(); }
    }

    /** The night [bedTs, endTs] against the earlier nights of the day log. Reads the database and analyses every run: call off the main thread. */
    static Result load(Context c, long bedTs, long endTs) {
        SQLiteDatabase db = DayLog.db(c);
        String key = "n|" + bedTs + "|" + endTs + "|" + r26Count(db, bedTs, endTs + 1);
        List<PulseWave.Snapshot> sn;
        synchronized (CACHE) { Object[] o = CACHE.get(key); sn = o == null ? null : castSnaps(o[0]); }
        if (sn == null) { sn = DayLog.pulseSnapshots(c, bedTs, endTs + 1); synchronized (CACHE) { CACHE.put(key, new Object[] {sn}); } }
        List<Double> earlier = new ArrayList<Double>();
        if (sn.size() >= MIN_RUNS) {
            Cursor q = db.rawQuery("SELECT ts FROM r18 WHERE state = 2 AND ts >= ? AND ts < ? ORDER BY ts", new String[] {String.valueOf(bedTs - 31L * 86400L), String.valueOf(bedTs - 600L)});
            long[] st = new long[q.getCount()]; int k = 0;
            try { while (k < st.length && q.moveToNext()) st[k++] = q.getLong(0); } finally { q.close(); }
            List<long[]> cl = SleepNight.clusters(Arrays.copyOf(st, k), DayLog.gapStates(db));
            for (int i = cl.size() - 1; i >= 0 && earlier.size() < MAX_EARLIER; i--) {
                long[] cc = cl.get(i);
                if (cc[1] >= bedTs) continue;
                long cnt = r26Count(db, cc[0], cc[1] + 1);
                if (cnt == 0) continue;
                String ek = "e|" + cc[0] + "|" + cc[1] + "|" + cnt;
                Double m;
                synchronized (CACHE) { Object[] o = CACHE.get(ek); m = o == null ? null : (Double) o[0]; }
                if (m == null) { m = nightMedian(DayLog.pulseSnapshots(c, cc[0], cc[1] + 1)); synchronized (CACHE) { CACHE.put(ek, new Object[] {m}); } }
                if (fin(m)) earlier.add(m);
            }
        }
        return of(sn, earlier);
    }

    @SuppressWarnings("unchecked")
    private static List<PulseWave.Snapshot> castSnaps(Object o) { return (List<PulseWave.Snapshot>) o; }

    // ------------------------------------------------------------------ the card (Rest page, Research mode)
    /** Adds the card to parent (hidden) and fills it from a worker thread; it stays hidden unless the night has MIN_RUNS or more runs. Never throws. */
    static void add(Context a, LinearLayout parent, final long bedTs, final long endTs) {
        try {
            final float k = a.getResources().getDisplayMetrics().density;
            final LinearLayout card = new LinearLayout(a);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackground(HealthViews.glass(a, 22));
            int pad = Math.round(16 * k); card.setPadding(pad, pad, pad, pad);
            TextView title = text(a, "PULSE-WAVE SNAPSHOTS · RESEARCH", 11, HealthViews.MUT, 400); title.setLetterSpacing(0.16f); card.addView(title);
            final TextView ln = text(a, "", 13.5f, HealthViews.INK, 400); card.addView(ln);
            final Chart ch = new Chart(a, bedTs, endTs);
            card.addView(ch, new LinearLayout.LayoutParams(-1, Math.round(84 * k)));
            final TextView nt = text(a, "", 11, HealthViews.MUT, 400); nt.setLineSpacing(0, 1.2f); card.addView(nt);
            card.setVisibility(View.GONE);
            LinearLayout.LayoutParams lc = new LinearLayout.LayoutParams(-1, -2); lc.topMargin = Math.round(12 * k);
            parent.addView(card, lc);
            final Context app = a.getApplicationContext();
            final Handler h = new Handler(Looper.getMainLooper());
            // 0.135.0 (STABILITY): single flight (a night of pulse-wave snapshots per load, at every Rest render in Research mode): a render while one runs leaves its
            // load as pulseNext, run on the main thread when the running one ends (so the newest card is still filled; it stays hidden until then, as before a load)
            final Runnable go = new Runnable() { @Override public void run() {
                pulseBusy = true;
                new Thread(new Runnable() { @Override public void run() {
                    Result r = null;
                    try { r = load(app, bedTs, endTs); } catch (Throwable ignored) { } finally { pulseBusy = false; }
                    final Result fr = r; final String s = line(r);
                    h.post(new Runnable() { @Override public void run() {
                        if (pulseNext != null && !pulseBusy) { Runnable nx = pulseNext; pulseNext = null; nx.run(); }      // 0.135.0 (STABILITY): the newest card's load
                        if (s == null) return;
                        try { ln.setText(s); nt.setText(note(fr)); ch.set(fr); card.setVisibility(View.VISIBLE); } catch (Throwable ignored) { }
                    } });
                } }, "night-pulse").start();
            } };
            if (pulseBusy) pulseNext = go; else go.run();
        } catch (Throwable ignored) { }
    }

    /** 0.135.0 (STABILITY): single-flight state of the "night-pulse" loader: busy set on the main thread before the thread starts, cleared in its finally;
     *  pulseNext = the newest card's load asked while one ran (main thread only). */
    private static volatile boolean pulseBusy;
    private static Runnable pulseNext;

    private static TextView text(Context c, String s, float sp, int color, int weight) {
        TextView t = new TextView(c);
        t.setText(s); t.setTextSize(sp); t.setTextColor(UxKit.muted(c, color)); t.setTypeface(HealthViews.font(c, weight)); t.setIncludeFontPadding(false);
        t.setPadding(0, Math.round(6 * c.getResources().getDisplayMetrics().density), 0, 0);
        return t;
    }

    /** Dots: run time from bed to end along x, perfusion % on y (50-150 %, clamped), a line at 100 %. */
    static final class Chart extends View {
        private final long t0, t1; private Result r;
        Chart(Context c, long t0, long t1) { super(c); this.t0 = t0; this.t1 = Math.max(t0 + 1, t1); setContentDescription("Perfusion of each pulse-wave snapshot through the night"); }
        void set(Result r) { this.r = r; invalidate(); }
        static float yOf(double pct, float h, float pad) { double v = Math.max(50.0, Math.min(150.0, pct)); return (float) (pad + (h - 2 * pad) * (150.0 - v) / 100.0); }
        @Override protected void onDraw(Canvas cv) {
            float w = getWidth(), h = getHeight(), pad = HealthViews.dp(getContext(), 6);
            if (w <= 0 || h <= 0) return;
            Paint ln = HealthViews.paint(0x33FFFFFF); ln.setStrokeWidth(HealthViews.dp(getContext(), 1));
            cv.drawLine(0, yOf(100, h, pad), w, yOf(100, h, pad), ln);
            Paint lb = HealthViews.paint(HealthViews.MUT); lb.setTextSize(HealthViews.dp(getContext(), 9));
            cv.drawText("100 %", 0, yOf(100, h, pad) - HealthViews.dp(getContext(), 3), lb);
            if (r == null) return;
            Paint d = HealthViews.paint(HealthViews.TEAL);
            for (int i = 0; i < r.t.length; i++) {
                float x = (float) (w * Math.max(0.0, Math.min(1.0, (r.t[i] - t0) / (double) (t1 - t0))));
                cv.drawCircle(x, yOf(r.pct[i], h, pad), HealthViews.dp(getContext(), 3.5f), d);
            }
        }
    }
}
