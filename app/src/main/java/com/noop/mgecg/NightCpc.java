package com.noop.mgecg;

// FILE VERSION 0.145.0 (17 Dec 2026): (REM) NEW. The Rest page's 'HEART-BREATHING COUPLING · H10 · RESEARCH' card: cardiopulmonary coupling (SleepCpc, Thomas et al. 2005;
//   agent cpcbuild's port of agent remhrv's method) from the night's Polar H10 chest ECG (the H10 recorder's own h10_ecg_<unix s>.csv files: phone_ms,sample_time_ns,uV, about
//   130 Hz). Ame 17 Dec 21:22: 'Complete everything we've discussed and incorporate it into the build'.
//   READING (memory-safe): each file is read twice as a stream: pass 1 finds the file's clock offset (min of phone_ms / 1000 - sample_time_ns / 1e9, SleepCpc.h10TimeAxis's rule
//   over the whole file); pass 2 feeds CHUNK_S (20 min) pieces, with OVERLAP_S (15 s) on each side, to SleepCpc.detectR and keeps the beats inside each piece's own 20 min, so a
//   whole night (about 4 M samples) is never held at once (a piece is about 160 k samples; detectR's filters copy only the piece). Beats from all files are joined in time order
//   and beats under 0.1 s apart at a join dropped (h10ecg's rule). Only beats inside [bed, end] are used. Files: in the app's folder (and packed ones, unpacked by
//   H10Validation.packedH10All) whose start second lies in [bed - 14 h, end].
//   SHOWN only when the night has 2 h or more of H10 ECG beats (gaps over 3 s not counted) and SleepCpc gives 4 or more windows; otherwise the card stays hidden. Worked out on its
//   own thread ('night-cpc', single flight), kept in memory per night (bed, end, the files' names and sizes): nothing is stored (no table, no prefs, no file of its own).
//   WORDS (OVERNIGHT 1, agent cpcpsg on 185 PhysioNet sleep-lab nights): the class lines say what each class was in sleep-lab tests (stable: 2 in 3 stretches steady or deep sleep,
//   most deep sleep stable; unstable: light, dreaming, brief waking, disturbed breathing; very slow swings: often awake or light, sometimes dreaming), never 'REM'; 'Not a sleep stage.
//   Checked against 185 sleep-lab nights (PhysioNet): a rough guide only.' The class line (high band above low band, SleepCpc.STABLE_RATIO 1.0) gave the best kappa on all 3 sets.
//   OVERNIGHT 4 (review 145b): a file last written before bed is skipped and a file still written after the night keys the cache as 'closed' (no re-parse while the H10 records on);
//   the worker runs at MIN_PRIORITY; the third class line reads 'swings slower than every 100 s were the strongest'. Opening an H10 night older than 3 days unpacks its archived h10_ecg
//   files to the cache folder through the existing 0.129.0 path (H10Validation.packedH10All); nothing else is written.
//   OVERNIGHT 6 (review145c NIT 4): the before-bed skip also covers those unpacked copies (ArchiveRead.extract gives each copy its original write time; a copy whose time is
//   unknown or could not be set carries the unpack time and is kept): it saves the parse, not the unpack.
//   LATENCY (OVERNIGHT 1, agent smoke145: 20-100 s a night on a phone): the card shows 'Working out heart-breathing coupling ...' at once while the worker runs (also after a page
//   redraw during the work), and a night already worked out fills at once from memory; only the night shown is worked out.

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

final class NightCpc {
    private NightCpc() {}

    static final double CHUNK_S = 1200.0, OVERLAP_S = 15.0, JOIN_MIN_S = 0.1, GAP_S = 3.0;
    static final double MIN_ECG_S = 7200.0;      // 2 h of H10 ECG beats in the night
    static final int MIN_WINDOWS = 4;
    static final long BEFORE_BED_S = 14L * 3600L;
    static final String PREFIX = "h10_ecg_", SUFFIX = ".csv";

    // ------------------------------------------------------------------ pure: one file as a stream
    /** pass 1: the file's clock offset (s) = min over its rows of phone_ms / 1000 - sample_time_ns / 1e9 (SleepCpc.h10TimeAxis's rule); NaN with no row. */
    static double offsetOf(Reader in) throws IOException {
        BufferedReader b = new BufferedReader(in, 1 << 16); String l; double off = Double.POSITIVE_INFINITY;
        while ((l = b.readLine()) != null) { long[] r = row(l); if (r != null) off = Math.min(off, r[0] / 1000.0 - r[1] / 1e9); }
        return Double.isInfinite(off) ? Double.NaN : off;
    }

    /** One csv row: {phone_ms, sample_time_ns, uV x 1000 (rounded)}; null for the header or a bad row. */
    static long[] row(String l) {
        if (l == null) return null;
        int a = l.indexOf(','), b = a < 0 ? -1 : l.indexOf(',', a + 1);
        if (a <= 0 || b <= a) return null;
        try { return new long[] { Long.parseLong(l.substring(0, a).trim()), Long.parseLong(l.substring(a + 1, b).trim()), Math.round(1000.0 * Double.parseDouble(l.substring(b + 1).trim())) }; }
        catch (NumberFormatException e) { return null; }
    }

    /** pass 2: the R peaks of one file, piece by piece (chunkS with overlapS each side), only those with lo <= t < hi; off = offsetOf of the same file. {times s, amplitudes uV}. */
    static double[][] peaksOf(Reader in, double off, double lo, double hi, double chunkS, double overlapS) throws IOException {
        BufferedReader b = new BufferedReader(in, 1 << 16); String l;
        int cap = (int) Math.min(4_000_000L, Math.max(1024L, (long) ((chunkS + 2 * overlapS) * 140)));
        double[] t = new double[cap], u = new double[cap]; int n = 0;
        List<double[]> outT = new ArrayList<>(), outA = new ArrayList<>();
        double core0 = Double.NaN;      // the current piece's own start
        while (true) {
            l = b.readLine();
            long[] r = l == null ? null : row(l);
            if (l != null && r == null) continue;
            double tt = r == null ? Double.NaN : r[1] / 1e9 + off;
            if (r != null && (tt < lo - overlapS || tt >= hi + overlapS)) continue;
            if (r != null && Double.isNaN(core0)) core0 = tt;
            boolean full = r != null && tt >= core0 + chunkS + overlapS;
            if (full || (r == null && n > 0)) {
                SleepCpc.Peaks p = SleepCpc.detectR(Arrays.copyOf(t, n), Arrays.copyOf(u, n));
                double c1 = r == null ? Double.POSITIVE_INFINITY : core0 + chunkS;
                double c0 = core0 <= t[0] + 1e-9 ? Double.NEGATIVE_INFINITY : core0;
                List<Double> kt = new ArrayList<>(), ka = new ArrayList<>();
                for (int i = 0; i < p.t.length; i++) if (p.t[i] >= c0 && p.t[i] < c1 && p.t[i] >= lo && p.t[i] < hi) { kt.add(p.t[i]); ka.add(p.amp[i]); }
                outT.add(toArr(kt)); outA.add(toArr(ka));
                if (r == null) break;
                // the next piece starts at c1, keeping overlapS before it
                double keepFrom = c1 - overlapS; int k = 0;
                for (int i = 0; i < n; i++) if (t[i] >= keepFrom) { t[k] = t[i]; u[k] = u[i]; k++; }
                n = k; core0 = c1;
            }
            if (r == null) break;
            if (n == t.length) { t = Arrays.copyOf(t, 2 * n); u = Arrays.copyOf(u, 2 * n); }
            t[n] = tt; u[n] = r[2] / 1000.0; n++;
        }
        return join(outT, outA);
    }

    private static double[] toArr(List<Double> l) { double[] o = new double[l.size()]; for (int i = 0; i < o.length; i++) o[i] = l.get(i); return o; }

    /** Pieces (or files) joined in time order; a beat under JOIN_MIN_S after the one kept before it is dropped. */
    static double[][] join(List<double[]> ts, List<double[]> as) {
        int tot = 0; for (double[] x : ts) tot += x.length;
        double[][] all = new double[tot][]; int k = 0;
        for (int p = 0; p < ts.size(); p++) for (int i = 0; i < ts.get(p).length; i++) all[k++] = new double[] { ts.get(p)[i], as.get(p)[i] };
        Arrays.sort(all, 0, k, new java.util.Comparator<double[]>() { @Override public int compare(double[] a, double[] b) { return Double.compare(a[0], b[0]); } });
        double[] t = new double[k], a = new double[k]; int m = 0;
        for (int i = 0; i < k; i++) { if (m > 0 && all[i][0] - t[m - 1] < JOIN_MIN_S) continue; t[m] = all[i][0]; a[m] = all[i][1]; m++; }
        return new double[][] { Arrays.copyOf(t, m), Arrays.copyOf(a, m) };
    }

    /** Seconds of the night covered by beats: the sum of beat-to-beat gaps of GAP_S or less. */
    static double coveredS(double[] t) { double s = 0; for (int i = 1; i < t.length; i++) { double d = t[i] - t[i - 1]; if (d > 0 && d <= GAP_S) s += d; } return s; }

    /** The unix second in h10_ecg_<s>.csv, or -1. */
    static long stamp(String name) {
        if (name == null || !name.startsWith(PREFIX) || !name.endsWith(SUFFIX)) return -1L;
        try { return Long.parseLong(name.substring(PREFIX.length(), name.length() - SUFFIX.length())); } catch (NumberFormatException e) { return -1L; }
    }

    /** The night's result for the card (null = hidden). */
    static final class Result { SleepCpc.Night night; double ecgS; long bed, end; }

    /** The night [bed, end] from its beats: null (hidden) under MIN_ECG_S of beats or MIN_WINDOWS windows. */
    static Result of(double[] t, double[] amp, long bed, long end) {
        if (t == null || t.length < 3) return null;
        double cov = coveredS(t);
        if (cov < MIN_ECG_S) return null;
        SleepCpc.Night nt = SleepCpc.analyse(t, amp, null);
        if (nt == null || nt.nWindows < MIN_WINDOWS) return null;
        Result r = new Result(); r.night = nt; r.ecgS = cov; r.bed = bed; r.end = end;
        return r;
    }

    // ------------------------------------------------------------------ words
    static String hm(double min) { long m = Math.round(min); return m >= 60 ? (m / 60) + " h " + (m % 60) + " m" : m + " m"; }
    static int pct(double share) { return (int) Math.round(100.0 * share); }

    /** 'Stable 4 h 18 m (49 %) · Unstable 3 h 3 m (35 %) · Very slow swings 1 h 21 m (16 %)'. */
    static String line1(SleepCpc.Night n) {
        return "Stable " + hm(n.minStable) + " (" + pct(n.shareStable) + " %) \u00b7 Unstable " + hm(n.minUnstable) + " (" + pct(n.shareUnstable) + " %) \u00b7 Very slow swings " + hm(n.minWakeRem) + " (" + pct(n.shareWakeRem) + " %)";
    }
    /** '245 windows of 8.5 min · 91 % of the night measured from the chest ECG'. */
    static String line2(Result r) {
        double night = Math.max(1.0, r.end - r.bed);
        return r.night.nWindows + " windows of 8.5 min \u00b7 " + Math.min(100, (int) Math.round(100.0 * r.ecgS / night)) + " % of the night measured from the chest ECG";
    }
    static final String NOTE = "Stable: your heartbeat rose and fell with each breath. Mostly settled sleep: in sleep-lab tests 2 in 3 stable stretches were steady or deep sleep, and most deep sleep shows as stable.\n"
            + "Unstable: heart rate and breathing swung together slowly (every 10-100 s). Seen in light sleep, dreaming sleep, brief waking, and when breathing is disturbed.\n"
            + "Very slow swings: swings slower than every 100 s were the strongest. Often awake or in light sleep; sometimes dreaming sleep.\n"
            + "Read from beat timing and R-wave height (breathing) on the H10. Method: Thomas et al. 2005; where the line between stable and unstable sits is a research choice.\n"
            + "Not a sleep stage. Checked against 185 sleep-lab nights (PhysioNet): a rough guide only.";
    /** Overnight 1 (O3): shown at once while the worker reads the night's H10 ECG (20-100 s a night on a phone, agent smoke145). */
    static final String WORKING = "Working out heart-breathing coupling from the H10 ECG (can take a minute or two)\u2026";

    // ------------------------------------------------------------------ files and cache (worker thread)
    private static final Map<String, Result> CACHE = new HashMap<>();
    private static final Object NONE_MARK = new Object();
    private static final Map<String, Object> NONE = new HashMap<>();

    static List<File> files(Context c, long bed, long end) {
        List<File> out = new ArrayList<>();
        File dir = c.getExternalFilesDir(null); if (dir == null) return out;
        File[] fs = dir.listFiles();
        if (fs != null) for (File f : fs) { long s = stamp(f.getName()); if (s >= bed - BEFORE_BED_S && s <= end && f.lastModified() / 1000L >= bed) out.add(f); }      // review 145b MINOR 2: a file last written before bed (a daytime stretch) is not parsed
        try { for (File f : H10Validation.packedH10All(dir, bed, bed - BEFORE_BED_S, end)) if (f.lastModified() / 1000L >= bed) out.add(f); } catch (Throwable ignored) { }      // OVERNIGHT 6 (review145c NIT 4): the same skip for unpacked copies (ArchiveRead.extract gives each its original write time)
        return out;
    }

    /** The night's card result, worked out once per night and file set (memory only). Worker thread only. */
    static Result load(Context c, long bed, long end) {
        List<File> fs = files(c, bed, end);
        if (fs.isEmpty()) return null;
        StringBuilder kb = new StringBuilder().append(bed).append('|').append(end);
        for (File f : fs) kb.append('|').append(f.getName()).append(':').append(f.lastModified() / 1000L > end + 60L ? "closed" : String.valueOf(f.length()));      // review 145b MINOR 2: a file still being written after the night does not re-parse the night
        String key = kb.toString();
        synchronized (CACHE) { if (CACHE.containsKey(key)) return CACHE.get(key); if (NONE.containsKey(key)) return null; }
        List<double[]> ts = new ArrayList<>(), as = new ArrayList<>();
        for (File f : fs) {
            try {
                double off; Reader r1 = new FileReader(f); try { off = offsetOf(r1); } finally { r1.close(); }
                if (Double.isNaN(off)) continue;
                Reader r2 = new FileReader(f); try { double[][] p = peaksOf(r2, off, bed, end, CHUNK_S, OVERLAP_S); ts.add(p[0]); as.add(p[1]); } finally { r2.close(); }
            } catch (Throwable ignored) { }
        }
        double[][] j = join(ts, as);
        Result res = of(j[0], j[1], bed, end);
        synchronized (CACHE) { if (res != null) CACHE.put(key, res); else NONE.put(key, NONE_MARK); if (CACHE.size() > 16) CACHE.clear(); if (NONE.size() > 64) NONE.clear(); }
        return res;
    }

    // ------------------------------------------------------------------ the card (Rest page)
    private static volatile boolean busy; private static Runnable next;
    /** Overnight 1 (O3): the last result per night (bed|end), the nights with none, and the night being worked out now ("" = none): a redraw fills or shows 'working' at once. */
    private static final Map<String, Result> BY_NIGHT = new HashMap<>(); private static final Map<String, Object> NONE_NIGHT = new HashMap<>(); private static volatile String working = "";
    static String nightKey(long bed, long end) { return bed + "|" + end; }
    /** The state a new card starts in: 1 = a result is in memory (filled at once), 2 = this night is being worked out ('working' line), 0 = hidden until the worker knows. */
    static int startState(long bed, long end) { String k = nightKey(bed, end); synchronized (CACHE) { if (BY_NIGHT.containsKey(k)) return 1; if (NONE_NIGHT.containsKey(k)) return 0; } return k.equals(working) ? 2 : 0; }

    /** Adds the card and fills it: at once from memory, else from a worker thread (with the 'working' line shown while it reads the H10 ECG); hidden unless the night has
     *  2 h or more of H10 ECG and 4 or more windows. Never throws. */
    static void add(Context a, LinearLayout parent, final long bed, final long end) {
        try {
            final float k = a.getResources().getDisplayMetrics().density;
            final LinearLayout card = new LinearLayout(a);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackground(HealthViews.glass(a, 22));
            int pad = Math.round(16 * k); card.setPadding(pad, pad, pad, pad);
            TextView title = text(a, "HEART-BREATHING COUPLING \u00b7 H10 \u00b7 RESEARCH", 11, HealthViews.MUT, 400); title.setLetterSpacing(0.16f); card.addView(title);
            final TextView l1 = text(a, "", 13.5f, HealthViews.INK, 400); card.addView(l1);
            final TextView l2 = text(a, "", 12, HealthViews.MUT, 400); card.addView(l2);
            final Strip st = new Strip(a, bed, end);
            card.addView(st, new LinearLayout.LayoutParams(-1, Math.round(18 * k)));
            final TextView nt = text(a, NOTE, 11, HealthViews.MUT, 400); nt.setLineSpacing(0, 1.2f); card.addView(nt);
            card.setVisibility(View.GONE);
            LinearLayout.LayoutParams lc = new LinearLayout.LayoutParams(-1, -2); lc.topMargin = Math.round(12 * k);
            parent.addView(card, lc);
            final String nk = nightKey(bed, end);
            int s0 = startState(bed, end);
            if (s0 == 1) { Result r0; synchronized (CACHE) { r0 = BY_NIGHT.get(nk); } fill(card, l1, l2, st, nt, r0); }
            else if (s0 == 2) workingState(card, l1, l2, st, nt);
            final Context app = a.getApplicationContext();
            final Handler h = new Handler(Looper.getMainLooper());
            final Runnable go = new Runnable() { @Override public void run() {
                busy = true;
                new Thread(new Runnable() { @Override public void run() {
                    try {
                        Result r = null; boolean any = false;
                        try {
                            List<File> fs = files(app, bed, end); any = !fs.isEmpty();
                            boolean have; synchronized (CACHE) { have = BY_NIGHT.containsKey(nk); }
                            if (any && !have) {
                                working = nk;
                                h.post(new Runnable() { @Override public void run() { try { if (card.getVisibility() != View.VISIBLE) workingState(card, l1, l2, st, nt); } catch (Throwable ignored) { } } });
                            }
                            if (any) r = load(app, bed, end);
                        } catch (Throwable ignored) { } finally { working = ""; busy = false; }
                        final Result fr = r;
                        synchronized (CACHE) { if (fr != null) BY_NIGHT.put(nk, fr); else NONE_NIGHT.put(nk, NONE_MARK); if (BY_NIGHT.size() > 16) BY_NIGHT.clear(); if (NONE_NIGHT.size() > 64) NONE_NIGHT.clear(); }
                        h.post(new Runnable() { @Override public void run() {
                            if (next != null && !busy) { Runnable nx = next; next = null; nx.run(); }
                            try { if (fr == null) card.setVisibility(View.GONE); else fill(card, l1, l2, st, nt, fr); } catch (Throwable ignored) { }
                        } });
                    } catch (Throwable ignored) { working = ""; busy = false; }
                } }, "night-cpc") { { setPriority(Thread.MIN_PRIORITY); } }.start();      // review 145b NIT 4: as DayLoad's back-fill
            } };
            if (busy) next = go; else go.run();
        } catch (Throwable ignored) { }
    }

    /** The card while the worker reads the H10 ECG: the 'working' line only. */
    private static void workingState(View card, TextView l1, TextView l2, Strip st, TextView nt) {
        l1.setText(WORKING); l2.setVisibility(View.GONE); st.setVisibility(View.GONE); nt.setVisibility(View.GONE); card.setVisibility(View.VISIBLE);
    }

    /** The card with a result. */
    private static void fill(View card, TextView l1, TextView l2, Strip st, TextView nt, Result r) {
        if (r == null) return;
        l1.setText(line1(r.night)); l2.setText(line2(r)); st.set(r.night);
        l2.setVisibility(View.VISIBLE); st.setVisibility(View.VISIBLE); nt.setVisibility(View.VISIBLE); card.setVisibility(View.VISIBLE);
    }

    /** The page is going away: a queued fill (holding its views) is dropped. */
    static void drop() { next = null; }

    private static TextView text(Context c, String s, float sp, int color, int weight) {
        TextView t = new TextView(c);
        t.setText(s); t.setTextSize(sp); t.setTextColor(UxKit.muted(c, color)); t.setTypeface(HealthViews.font(c, weight)); t.setIncludeFontPadding(false);
        t.setPadding(0, Math.round(6 * c.getResources().getDisplayMetrics().density), 0, 0);
        return t;
    }

    /** Colour of a class on the strip: stable teal, unstable gold, very slow swings violet. */
    static int colour(int cls) { return cls == SleepCpc.STABLE ? 0xFF2EC4B6 : cls == SleepCpc.WAKE_REM ? HealthViews.VIOLET : HealthViews.GOLD; }

    /** A thin strip over the night (bed .. end): each window at its centre, one step wide, in its class colour; unmeasured time is empty. */
    static final class Strip extends View {
        private final long t0, t1; private SleepCpc.Night n; private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG), bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        Strip(Context c, long t0, long t1) { super(c); this.t0 = t0; this.t1 = Math.max(t0 + 1, t1); bg.setColor(0x14FFFFFF); setContentDescription("Heart-breathing coupling through the night"); }
        void set(SleepCpc.Night n) { this.n = n; invalidate(); }
        @Override protected void onDraw(Canvas cv) {
            float w = getWidth(), h = getHeight();
            cv.drawRect(0, h * 0.25f, w, h * 0.75f, bg);
            if (n == null) return;
            double half = n.step / SleepCpc.FS / 2.0;
            for (SleepCpc.Window x : n.windows) {
                if (x == null) continue;
                float a = (float) (w * (x.centreS - half - t0) / (double) (t1 - t0)), b = (float) (w * (x.centreS + half - t0) / (double) (t1 - t0));
                if (b < 0 || a > w) continue;
                p.setColor(colour(x.cls)); cv.drawRect(Math.max(0, a), 0, Math.min(w, b), h, p);
            }
        }
    }
}
