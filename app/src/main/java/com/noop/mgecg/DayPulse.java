package com.noop.mgecg;

// FILE VERSION 0.145.0 (17 Dec 2026): (BURSTS) NEW. DAYTIME PULSE SNAPSHOTS: HR, HRV (RMSSD) and breathing from the strap's own 40-s green pulse bursts (R26, layout 26),
//   the one daytime source that does not depend on the strap's beat-interval slots (Ame 17 Dec 19:47 'Do items 1-3 in the build', item 2). R26 is already kept: daylog.db
//   table r26 since 0.119.0 (DayLog.ingest, 30 days; read here through DayLog.r26Rows, read only). Nothing is stored, no table or column changes.
//   THE BURST (agent r26, 17 Dec; OBSERVED on 219,196 frames): 25 samples a second (first sample i32 @23 + 24 int16 differences @27, clipped at +-32,767), 1 record a second, up to
//   40 records a burst (byte 21 = burst counter, +1 a burst), about every 20 min (15 or 20 min after the end of the last one, minus up to 79 s), the waveform = R20 green channel 1
//   at 25 Hz. PulseWave decodes it (samples, saturated steps, segments by record counter / second / burst number).
//   BEATS (documented in PulseWave.beats, reused): the pulse is minus the raw green; 50-ms moving average; the steepest upstroke of each beat = a local maximum of the derivative
//   above 0.3 x its 90th percentile, 0.3 s refractory (the larger wins), time by a parabola through the derivative (sub-sample); foot and peak around it; a beat is ok with a
//   10-90 % rise of 20-500 ms, no saturated step between foot and peak, and an amplitude within 0.4-2.5 x the run's median.
//   CLEAN INTERVALS (here): consecutive ok beats 0.3-2.0 s apart and within 20 % of the burst's median of those (a missed or extra beat falls out); clean beats = the beats that
//   touch a clean interval. Per burst: HR = 60 / median clean interval (8 or more, else PulseWave's run HR); RMSSD = root mean square of the differences of consecutive clean
//   intervals (sharing a beat), only with CLEAN_MIN_BEATS (30) or more clean beats and 10 or more differences; breathing = BreathEst's fusion (spectral peak, AR pole, count; the
//   three within 2 a minute) on the clean intervals over the longest whole-second window inside them (30 s or more; BreathEst was checked on 60 / 120-s windows, so a 30-40 s
//   window is an extrapolation, said on the card); quality = PulseWave's 0-100 run quality (usable from QUALITY_MIN 50).
//   LIMITS: 25 samples a second puts each beat time on a 40-ms grid before the parabola (a few ms after it on clean beats; more with motion), so RMSSD under ~15 ms is not
//   resolved; bursts start at the first quiet moment, so most come while still; no daytime chest-strap check of these values yet (OPEN). Research only, not a medical measure.
//   SHOWN on the Today page (HealthActivity) as 'DAYTIME PULSE SNAPSHOTS': a line, a small chart (pulse rate of each usable burst through the day) and the last usable bursts
//   with time, pulse, breathing and quality; bursts that are not usable are counted, not listed. Worked out on its own thread ('day-pulse'), single flight, kept in memory by the r26 row count.
//   REVIEW 145: F2 the cache key is from | r26 count (to moves every refresh) and a new card shows the last list for the same day at once, before the worker (no vanish / jump each
//   minute); F4 the note says 'within 2 bpm in 43 of 43 awake checks (99 % asleep)'; NIT 10 the worker body is in try / catch and drop() lets the page release a queued fill.
//   DAYVAL TWEAK (agent dayval, strap A against the Polar H10, 17 Dec; OBSERVED): usable burst pulse rate within 2 bpm of the chest strap in 43 of 43 awake bursts (bias -0.1); burst RMSSD reads
//   high awake (+4.6 ms, rank r .65, n 39) but holds asleep (+2.8 ms, r .89, n 141). So RMSSD is shown only for a burst while asleep (the strap's state 2 / 3 in half or more of its
//   seconds, from table r18's state column); awake bursts show pulse rate and breathing. Not-usable awake bursts read +4.5 bpm (32 % within 5): hidden.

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
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

final class DayPulse {
    private DayPulse() {}

    static final int CLEAN_MIN_BEATS = 30, RMSSD_MIN_DIFFS = 10, HR_MIN_CLEAN = 8, BR_MIN_S = 30;
    static final double CLEAN_SHARE = 0.20, IBI_LO = 0.3, IBI_HI = 2.0;
    static final int QUALITY_MIN = PulseWave.QUALITY_MIN;
    static final int LIST_MAX = 8;

    /** One burst. */
    static final class Snap {
        long start;                       // strap second of the first record
        int records, beats, clean;        // records, ok beats, clean beats
        int diffs;                        // successive differences behind the RMSSD
        double hr = Double.NaN, rmssd = Double.NaN, br = Double.NaN;      // bpm, ms, a minute (NaN = not worked out)
        double still = Double.NaN;        // share of its seconds without movement (acc step <= 0.05 g)
        int quality;                      // PulseWave's run quality 0-100
        boolean asleep;                   // the strap's state 2 / 3 in half or more of the burst's seconds (RMSSD shown only then)
        double rmssdAll = Double.NaN;     // the RMSSD worked out whatever the state (rmssd = this when asleep, else NaN)
        boolean usable() { return quality >= QUALITY_MIN && !Double.isNaN(hr); }
    }

    private static boolean fin(double v) { return !Double.isNaN(v) && !Double.isInfinite(v); }

    /** Clean intervals of a burst's ok beats (time order): {beat times t[k] (the beat that ends interval k), intervals ms[k], index of the beat that starts it}; see the header. */
    static double[][] clean(List<PulseWave.Beat> ok) {
        int n = ok == null ? 0 : ok.size();
        double[] d = new double[Math.max(0, n - 1)]; int nd = 0; int[] at = new int[d.length];
        for (int k = 1; k < n; k++) { double x = ok.get(k).t - ok.get(k - 1).t; if (x >= IBI_LO && x <= IBI_HI) { d[nd] = x; at[nd] = k; nd++; } }
        if (nd == 0) return new double[][] { new double[0], new double[0], new double[0] };
        double m = PulseWave.median(d, nd);
        double[] t = new double[nd], v = new double[nd], s = new double[nd]; int c = 0;
        for (int i = 0; i < nd; i++) if (Math.abs(d[i] - m) <= CLEAN_SHARE * m) { t[c] = ok.get(at[i]).t; v[c] = 1000.0 * d[i]; s[c] = at[i] - 1; c++; }
        return new double[][] { Arrays.copyOf(t, c), Arrays.copyOf(v, c), Arrays.copyOf(s, c) };
    }

    /** The number of distinct beats touching a clean interval. */
    static int cleanBeats(double[][] c) {
        int n = c[0].length, k = 0; int last = Integer.MIN_VALUE;
        for (int i = 0; i < n; i++) { int a = (int) c[2][i]; if (a != last) k++; k++; last = a + 1; }
        return k;
    }

    /** {RMSSD ms, differences}: consecutive clean intervals that share a beat (interval i ends where i + 1 starts). */
    static double[] rmssd(double[][] c) {
        int n = c[0].length; double ss = 0; int k = 0;
        for (int i = 1; i < n; i++) if ((int) c[2][i] == (int) c[2][i - 1] + 1) { double x = c[1][i] - c[1][i - 1]; ss += x * x; k++; }
        return new double[] { k > 0 ? Math.sqrt(ss / k) : Double.NaN, k };
    }

    /** BreathEst's fusion on the clean intervals over the longest whole-second window that lies inside them (BR_MIN_S or more); NaN when none or not valid. */
    static double breathing(double[][] c) {
        int n = c[0].length; if (n < 10) return Double.NaN;
        double end = c[0][n - 1], first = c[0][0];
        int w = (int) Math.floor(end - first - 0.5);
        if (w < BR_MIN_S) return Double.NaN;
        BreathEst.Fusion f = BreathEst.fusionWindow(c[0], c[1], n, end, w);
        return f != null && f.valid ? f.perMin : Double.NaN;
    }

    /** One burst's records (any order) to a snapshot, awake (no RMSSD shown); null when there is no R26 record. */
    static Snap of(List<byte[]> recs) { return of(recs, false); }

    /** One burst's records to a snapshot; asleep = the strap's state 2 / 3 in half or more of its seconds (RMSSD shown only then). */
    static Snap of(List<byte[]> recs, boolean asleep) {
        PulseWave.Run r = PulseWave.analyseRun(recs, null);
        if (r == null) return null;
        Snap s = new Snap();
        s.start = r.start; s.records = r.records; s.beats = r.beats; s.quality = r.quality; s.still = r.cMot;
        double[][] c = clean(r.beatList);
        s.clean = c[0].length == 0 ? 0 : cleanBeats(c);
        int nc = c[1].length;
        if (nc >= HR_MIN_CLEAN) { double m = PulseWave.median(c[1], nc); s.hr = m > 0 ? 60000.0 / m : Double.NaN; } else s.hr = r.hr;
        double[] rm = rmssd(c); s.diffs = (int) rm[1];
        if (s.clean >= CLEAN_MIN_BEATS && s.diffs >= RMSSD_MIN_DIFFS) s.rmssdAll = rm[0];
        s.asleep = asleep; s.rmssd = asleep ? s.rmssdAll : Double.NaN;
        s.br = breathing(c);
        return s;
    }

    /** The strap's sleep states of the seconds [fromTs, toTs) (table r18's state column); null or empty = not known (awake). */
    interface States { int[] of(long fromTs, long toTs); }

    /** Asleep: state 2 or 3 in half or more of the states given. */
    static boolean asleep(int[] st) { if (st == null || st.length == 0) return false; int k = 0; for (int x : st) if (x == 2 || x == 3) k++; return 2 * k >= st.length; }

    /** Every burst (PulseWave.splitRuns) of the stored rows that starts in [from, to), oldest first; awake (no RMSSD shown). */
    static List<Snap> day(List<byte[]> rows, long from, long to) { return day(rows, from, to, null); }

    /** As day(rows, from, to), each burst's state from st (null = awake). */
    static List<Snap> day(List<byte[]> rows, long from, long to, States st) {
        List<Snap> out = new ArrayList<>();
        for (List<byte[]> g : PulseWave.splitRuns(rows)) {
            if (g.isEmpty()) continue;
            long t0 = PulseWave.ts(g.get(0));
            if (t0 < from || t0 >= to) continue;
            boolean sl = false;
            if (st != null) { try { sl = asleep(st.of(t0, PulseWave.ts(g.get(g.size() - 1)) + 1)); } catch (Throwable ignored) { } }
            Snap s = of(g, sl);
            if (s != null) out.add(s);
        }
        return out;
    }

    // ------------------------------------------------------------------ words
    static int usable(List<Snap> l) { int k = 0; if (l != null) for (Snap s : l) if (s.usable()) k++; return k; }
    static double medianOf(List<Snap> l, int what) {
        List<Double> v = new ArrayList<>();
        if (l != null) for (Snap s : l) { if (!s.usable()) continue; double x = what == 0 ? s.hr : what == 1 ? s.rmssd : s.br; if (fin(x)) v.add(x); }
        return PulseWave.median(v);
    }
    static String hm(long ts, TimeZone tz) { Calendar c = Calendar.getInstance(tz == null ? TimeZone.getDefault() : tz, Locale.UK); c.setTimeInMillis(ts * 1000L); return String.format(Locale.UK, "%02d:%02d", c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE)); }

    /** The card's line: 'N snapshots today, M usable: pulse 71, RMSSD 24 ms, breathing 14 (middle values)'; null with no snapshot. */
    static String line(List<Snap> l) {
        if (l == null || l.isEmpty()) return null;
        int u = usable(l);
        StringBuilder b = new StringBuilder().append(l.size()).append(l.size() == 1 ? " snapshot today, " : " snapshots today, ").append(u).append(" usable");
        if (u == 0) return b.append(" (all moving or unclear)").toString();
        double h = medianOf(l, 0), r = medianOf(l, 1), br = medianOf(l, 2);
        b.append(": pulse ").append(Math.round(h));
        if (fin(br)) b.append(", breathing ").append(Math.round(br));
        if (fin(r)) b.append(", RMSSD ").append(Math.round(r)).append(" ms asleep");
        return b.append(" (middle values)").toString();
    }

    /** One list row of a usable burst: '14:20  pulse 72 · breathing 15 · quality 81'; asleep with an RMSSD: '03:20  pulse 58 · RMSSD 18 ms (asleep) · quality 90'; a burst that is
     *  not usable: null (not listed). */
    static String row(Snap s, TimeZone tz) {
        if (s == null || !s.usable()) return null;
        StringBuilder b = new StringBuilder(hm(s.start, tz)).append("  ");
        b.append("pulse ").append(Math.round(s.hr));
        if (fin(s.br)) b.append(" \u00b7 breathing ").append(Math.round(s.br));
        if (fin(s.rmssd)) b.append(" \u00b7 RMSSD ").append(Math.round(s.rmssd)).append(" ms (asleep)");
        return b.append(" \u00b7 quality ").append(s.quality).toString();
    }

    static final String NOTE = "About every 20 minutes the strap records 40 s of its green pulse light (25 samples a second). The app finds each beat in it: pulse rate and breathing "
            + "(from the beat timing over 30-40 s; the breathing method was checked on 1-2 minute windows, not on these). Only usable bursts are listed (quality " + QUALITY_MIN
            + " or more of 100; a burst while you move gives none). Against your chest strap a usable burst's pulse rate was within 2 bpm in 43 of 43 awake checks (99 % asleep); its RMSSD read about 5 ms high "
            + "while awake, so RMSSD is shown only for a burst while asleep (" + CLEAN_MIN_BEATS + " or more clean beats). Research only, not a medical measure.";

    // ------------------------------------------------------------------ the card (Today page; worker thread 'day-pulse')
    private static final Object LOCK = new Object();
    private static String cacheKey; private static List<Snap> cacheVal; private static long cacheFrom = Long.MIN_VALUE;      // review 145 F2: key = from | r26 count
    private static volatile boolean busy; private static Runnable next;

    /** Review 145 F2: the cache key, from + "|" + the r26 row count of [from, to) (to moves at every refresh; a new burst changes the count). */
    static String key(long from, long count) { return from + "|" + count; }

    /** Review 145 F2: the list last worked out for this 'from', or null (then the card waits for the worker). */
    static List<Snap> cached(long from) { synchronized (LOCK) { return cacheFrom == from ? cacheVal : null; } }

    /** Review 145 NIT 10: the page is going away: a queued fill (holding its views) is dropped. */
    static void drop() { next = null; }

    /** The rows text: the last LIST_MAX usable bursts, one a line. */
    static String rowsText(List<Snap> l, TimeZone tz) {
        StringBuilder rb = new StringBuilder();
        if (l == null) return "";
        List<String> rs = new ArrayList<>(); for (Snap x : l) { String r = row(x, tz); if (r != null) rs.add(r); }
        for (int i = Math.max(0, rs.size() - LIST_MAX); i < rs.size(); i++) { if (rb.length() > 0) rb.append('\n'); rb.append(rs.get(i)); }
        return rb.toString();
    }

    private static long r26Count(SQLiteDatabase db, long from, long to) {
        Cursor q = db.rawQuery("SELECT COUNT(*) FROM r26 WHERE ts >= ? AND ts < ?", new String[] { String.valueOf(from), String.valueOf(to) });
        try { return q.moveToFirst() ? q.getLong(0) : 0L; } finally { q.close(); }
    }

    /** Today's bursts [from, to) from the day log (read only; kept in memory by the row count). Worker thread only. */
    static List<Snap> load(Context c, long from, long to) {
        String key = key(from, r26Count(DayLog.db(c), from, to));
        synchronized (LOCK) { if (key.equals(cacheKey) && cacheVal != null) return cacheVal; }
        final SQLiteDatabase db = DayLog.db(c);
        List<Snap> l = day(DayLog.r26Rows(c, from, to), from, to, new States() { @Override public int[] of(long a, long b) {
            Cursor q = db.rawQuery("SELECT state FROM r18 WHERE ts >= ? AND ts < ?", new String[] { String.valueOf(a), String.valueOf(b) });
            try { int[] o = new int[q.getCount()]; int k = 0; while (k < o.length && q.moveToNext()) o[k++] = q.isNull(0) ? 0 : q.getInt(0); return o; } finally { q.close(); }
        } });
        synchronized (LOCK) { cacheKey = key; cacheVal = l; cacheFrom = from; }
        return l;
    }

    /** Adds the card (hidden) and fills it from a worker thread; it stays hidden with no burst in [from, to). Never throws. */
    static void add(Context a, LinearLayout parent, final long from, final long to) {
        try {
            final float k = a.getResources().getDisplayMetrics().density;
            final LinearLayout card = new LinearLayout(a);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackground(HealthViews.glass(a, 22));
            int pad = Math.round(16 * k); card.setPadding(pad, pad, pad, pad);
            TextView title = text(a, "DAYTIME PULSE SNAPSHOTS \u00b7 RESEARCH", 11, HealthViews.MUT, 400); title.setLetterSpacing(0.16f); card.addView(title);
            final TextView ln = text(a, "", 13.5f, HealthViews.INK, 400); card.addView(ln);
            final Chart ch = new Chart(a, from, to);
            card.addView(ch, new LinearLayout.LayoutParams(-1, Math.round(84 * k)));
            final TextView rows = text(a, "", 12, HealthViews.INK, 400); rows.setLineSpacing(0, 1.25f); card.addView(rows);
            final TextView nt = text(a, NOTE, 11, HealthViews.MUT, 400); nt.setLineSpacing(0, 1.2f); card.addView(nt);
            card.setVisibility(View.GONE);
            LinearLayout.LayoutParams lc = new LinearLayout.LayoutParams(-1, -2); lc.topMargin = Math.round(12 * k);
            parent.addView(card, lc);
            final Context app = a.getApplicationContext();
            final Handler h = new Handler(Looper.getMainLooper());
            List<Snap> was = cached(from);                                                   // review 145 F2: the last list for this day at once, no 60-s vanish / jump
            if (was != null) fill(card, ln, rows, ch, was, line(was), rowsText(was, TimeZone.getDefault()));
            final Runnable go = new Runnable() { @Override public void run() {
                busy = true;
                new Thread(new Runnable() { @Override public void run() {
                    try {                                                                    // review 145 NIT 10: nothing on this worker may throw out of it
                        List<Snap> l = null;
                        try { l = load(app, from, to); } catch (Throwable ignored) { } finally { busy = false; }
                        final List<Snap> fl = l; final String s = line(l); final String rt = rowsText(l, TimeZone.getDefault());
                        h.post(new Runnable() { @Override public void run() {
                            if (next != null && !busy) { Runnable nx = next; next = null; nx.run(); }
                            fill(card, ln, rows, ch, fl, s, rt);
                        } });
                    } catch (Throwable ignored) { busy = false; }
                } }, "day-pulse") { { setPriority(Thread.MIN_PRIORITY); } }.start();      // review 145b NIT 4
            } };
            if (busy) next = go; else go.run();
        } catch (Throwable ignored) { }
    }

    /** Fills the card and shows it (main thread); nothing when there is no line (no burst). Never throws. */
    private static void fill(View card, TextView ln, TextView rows, Chart ch, List<Snap> l, String s, String rt) {
        if (s == null) return;
        try { ln.setText(s); rows.setText(rt); ch.set(l); card.setVisibility(View.VISIBLE); } catch (Throwable ignored) { }
    }

    private static TextView text(Context c, String s, float sp, int color, int weight) {
        TextView t = new TextView(c);
        t.setText(s); t.setTextSize(sp); t.setTextColor(UxKit.muted(c, color)); t.setTypeface(HealthViews.font(c, weight)); t.setIncludeFontPadding(false);
        t.setPadding(0, Math.round(6 * c.getResources().getDisplayMetrics().density), 0, 0);
        return t;
    }

    /** Dots: usable bursts only, time from 'from' to 'to' along x, pulse rate on y (40-130 bpm, clamped); filled = awake, ring = asleep. */
    static final class Chart extends View {
        private final long t0, t1; private List<Snap> l;
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG), ring = new Paint(Paint.ANTI_ALIAS_FLAG), grid = new Paint(Paint.ANTI_ALIAS_FLAG);
        Chart(Context c, long t0, long t1) {
            super(c); this.t0 = t0; this.t1 = Math.max(t0 + 1, t1); setContentDescription("Pulse rate of each daytime pulse snapshot");
            fill.setColor(HealthViews.ROSE); ring.setColor(0xFF8A93A0); ring.setStyle(Paint.Style.STROKE); ring.setStrokeWidth(1.5f * c.getResources().getDisplayMetrics().density); grid.setColor(0x22FFFFFF);
        }
        void set(List<Snap> l) { this.l = l; invalidate(); }
        @Override protected void onDraw(Canvas cv) {
            float w = getWidth(), h = getHeight(), d = getResources().getDisplayMetrics().density, r = 3.5f * d;
            cv.drawLine(0, h - 1, w, h - 1, grid);
            if (l == null) return;
            for (Snap s : l) {
                float x = (float) (w * (s.start - t0) / (double) (t1 - t0)); x = Math.max(r, Math.min(w - r, x));
                if (s.usable()) { double v = Math.max(40, Math.min(130, s.hr)); float y = (float) (h - r - (h - 2 * r) * (v - 40) / 90.0); cv.drawCircle(x, y, s.asleep ? r * 0.8f : r, s.asleep ? ring : fill); }
            }
        }
    }
}
