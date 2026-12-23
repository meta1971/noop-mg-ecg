package com.noop.mgecg;

// FILE VERSION 0.151.0 (23 Dec 2026): (CHEST) NEW. The Rest page's card 'BREATHING AND POSITION, CHEST BELT' (NightChest's numbers, NightChestArt's drawings). Shown only on a night with an
//   hour or more of the H10's chest acceleration. The night is read on its own thread ('night-chest', lowest priority), one night at a time, only while its card is on screen: when the card
//   goes (page closed, another night), the reading stops within a moment. The result is kept in memory and in one small text file a night (files/night_chest/night_chest_<bed>.txt, about
//   5 KB, own versioned format); no database, no preferences. Packed files are read straight from the archive zip: nothing is unpacked to disk. Tap = how it is read.

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.os.Handler;
import android.os.Looper;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;

final class NightChestCard {
    private NightChestCard() {}

    static final String DIR = "night_chest";

    // ------------------------------------------------------------------ files (worker thread)
    /** The night's h10_acc files, plain and packed, start order. */
    static List<NightChest.Src> files(Context c, final long bed, final long end) {
        List<NightChest.Src> out = new ArrayList<>(); final File dir = c.getExternalFilesDir(null); if (dir == null) return out;
        File[] fs = dir.listFiles();
        if (fs != null) for (final File f : fs) if (NightChest.wanted(f.getName(), bed, end)) out.add(new NightChest.Src() {
            @Override public String name() { return f.getName(); } @Override public long bytes() { return f.length(); } @Override public long mtimeS() { return f.lastModified() / 1000L; }
            @Override public InputStream open() throws IOException { return new FileInputStream(f); } });
        String[] span = ArchiveRead.daySpan(bed - NightChest.BEFORE_S, end, TimeZone.getDefault());
        for (final ArchiveRead.Entry e : ArchiveRead.find(dir, new ArchiveRead.Want() { @Override public boolean take(String n, long st, long mt) { return NightChest.wanted(n, bed, end) && !new File(dir, n).exists(); } }, span[0], span[1])) out.add(new NightChest.Src() {
            @Override public String name() { return e.name; } @Override public long bytes() { return e.bytes; } @Override public long mtimeS() { return e.mtimeMs / 1000L; }
            @Override public InputStream open() throws IOException { return ArchiveRead.openChecked(e); } });
        Collections.sort(out, new java.util.Comparator<NightChest.Src>() { @Override public int compare(NightChest.Src a, NightChest.Src b) { return Long.compare(NightChest.stamp(a.name()), NightChest.stamp(b.name())); } });
        return out;
    }

    private static File dir(Context c) { return new File(c.getFilesDir(), DIR); }

    private static NightChest.Night read(File f) {
        if (!f.isFile() || f.length() > (1 << 20)) return null;
        try { InputStream in = new FileInputStream(f); try { return NightChest.load(new String(ArchiveRead.readAll(in), StandardCharsets.UTF_8)); } finally { in.close(); } } catch (IOException e) { return null; }
    }

    /** Every cached night that can be read. */
    static List<NightChest.Night> cached(Context c) {
        List<NightChest.Night> out = new ArrayList<>(); File[] fs = dir(c).listFiles();
        if (fs != null) java.util.Arrays.sort(fs, new java.util.Comparator<File>() { @Override public int compare(File a, File b) { return a.getName().compareTo(b.getName()); } });
        if (fs != null) for (File f : fs) if (f.getName().startsWith("night_chest_")) { NightChest.Night r = read(f); if (r != null) out.add(r); }
        return out;
    }

    /** A cut write is no harm: NightChest.load refuses a text without its END line, and the night is read again. */
    private static void write(Context c, NightChest.Night r) {
        try { File d = dir(c); d.mkdirs(); FileOutputStream o = new FileOutputStream(new File(d, NightChest.fileName(r.bed))); try { o.write(NightChest.save(r).getBytes(StandardCharsets.UTF_8)); } finally { o.close(); } } catch (IOException ignored) { }
    }

    /** mg_night_chest.csv from the cached nights; null without one. Reads no recording. */
    static String exportCsv(Context c, long since) { return NightChest.csv(cached(c), since, TimeZone.getDefault()); }

    // ------------------------------------------------------------------ the job (state on the main thread)
    private static final class Job { final long bed, end; volatile boolean stop; boolean working; Job(long bed, long end) { this.bed = bed; this.end = end; } }
    private static Job job;                 // the reading that runs now (one at a time)
    private static Card cur;                // the card on screen, null when there is none
    private static final Handler H = new Handler(Looper.getMainLooper());
    private static final Object NONE = new Object();
    private static final Map<String, Object> MEM = new HashMap<>();      // bed|end -> Night or NONE

    private static void start(final Context app, final long bed, final long end) {
        final Job j = new Job(bed, end); job = j;
        Thread t = new Thread(new Runnable() { @Override public void run() {
            NightChest.Night r = null; boolean keep = true;
            try {
                List<NightChest.Src> fs = files(app, bed, end);
                NightChest.Night old = read(new File(dir(app), NightChest.fileName(bed))), kept = NightChest.keptFor(cached(app), bed);
                if (NightChest.fresh(old, bed, end, fs, kept != null)) r = old;
                else if (!fs.isEmpty()) {
                    H.post(new Runnable() { @Override public void run() { if (job != j) return; j.working = true; if (cur != null && cur.is(bed, end)) cur.working(); } });
                    r = NightChest.work(fs, bed, end, kept == null ? null : kept.up, kept == null ? 0L : kept.bed, new NightChest.Stop() { @Override public boolean stop() { return j.stop; } });
                    if (r != null && r.whole) write(app, r);
                    else if (r == null && old != null && old.end == Math.min(end, bed + NightChest.MAX_NIGHT_S)) r = old;      // could not be read again: what was kept
                }
            } catch (Throwable e) { r = null; keep = false; }
            final NightChest.Night fr = r; final boolean k = keep && !j.stop;
            H.post(new Runnable() { @Override public void run() {
                if (job == j) job = null;
                if (k) { if (MEM.size() > 16) MEM.clear(); MEM.put(bed + "|" + end, fr != null && fr.shown() ? fr : NONE); }
                Card c = cur; if (c == null) return;
                if (c.is(bed, end) && !j.stop) c.show(fr != null && fr.shown() ? fr : null); else c.ask();
            } });
        } }, "night-chest");
        t.setPriority(Thread.MIN_PRIORITY); t.start();
    }

    // ------------------------------------------------------------------ the card
    /** Adds the card (hidden until it has something to show). n = the night on the page. Main thread. */
    static void add(Context a, LinearLayout parent, SleepNight.Night n) {
        if (n == null || n.endTs <= n.bedTs) return;
        List<double[]> strap = new ArrayList<>(); for (BreathEst.Est e : SleepNight.nightWindows(n.brAll)) strap.add(new double[] {e.start, e.perMin});
        Card c = new Card(a, n.bedTs, n.endTs, n.brMedian, strap);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2); lp.topMargin = c.dp(12); parent.addView(c, lp);
    }

    private static final class Card extends LinearLayout {
        final long bed, end; final double strap; final List<double[]> strapWin; final float k; boolean done;
        Card(Context a, long bed, long end, double strap, List<double[]> strapWin) {
            super(a); this.bed = bed; this.end = end; this.strap = strap; this.strapWin = strapWin; k = a.getResources().getDisplayMetrics().density;
            setOrientation(VERTICAL); setBackground(HealthViews.glass(a, 22)); int p = dp(16); setPadding(p, p, p, p); setVisibility(GONE);
            Object m = MEM.get(bed + "|" + end); if (m instanceof NightChest.Night) show((NightChest.Night) m); else if (m == NONE) done = true;
        }
        int dp(float v) { return Math.round(v * k); }
        boolean is(long b, long e) { return bed == b && end == e; }

        @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); cur = this; ask(); }
        @Override protected void onDetachedFromWindow() {
            super.onDetachedFromWindow(); if (cur == this) cur = null;
            final Job j = job; if (j != null && is(j.bed, j.end)) H.postDelayed(new Runnable() { @Override public void run() { if (job == j && (cur == null || !cur.is(j.bed, j.end))) j.stop = true; } }, 500L);      // a page drawn again asks for the same night at once: its reading goes on
        }
        /** Starts this night's reading, or stops another night's first (its end asks again). */
        void ask() {
            if (done) return;
            if (job == null) start(getContext().getApplicationContext(), bed, end); else if (!is(job.bed, job.end) || job.stop) job.stop = true; else if (getVisibility() != VISIBLE && job.working) working();
        }

        void working() { removeAllViews(); addView(title()); addView(text(NightChest.WORKING, 13.5f, HealthViews.INK, 400, 8)); setVisibility(VISIBLE); }

        void show(final NightChest.Night r) {
            done = true; removeAllViews(); setOnClickListener(null); setClickable(false);
            if (r == null) { setVisibility(GONE); return; }
            final double med = r.median(); final int most = r.most();
            addView(title());
            LinearLayout top = new LinearLayout(getContext()); top.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout l = new LinearLayout(getContext()); l.setOrientation(VERTICAL);
            l.addView(text(NightChest.one(med), 40, HealthViews.INK, 300, 6)); l.addView(text("breaths a minute", 13.5f, HealthViews.INK, 400, 0));
            l.addView(text(NightChest.clearLine(r), 12, HealthViews.MUT, 400, 4)); l.addView(text(NightChest.strapLine(med, strap), 13, HealthViews.INK, 400, 10));
            top.addView(l, new LayoutParams(0, -2, 1f));
            if (most != ChestAcc.UNSURE) {
                LinearLayout f = new LinearLayout(getContext()); f.setOrientation(VERTICAL); f.setGravity(Gravity.CENTER_HORIZONTAL);
                f.addView(new Art(getContext(), r, most, NightChest.mostLine(r)), new LayoutParams(dp(NightChestArt.FIG_W), dp(NightChestArt.FIG_H)));
                TextView cap = text(NightChest.mostLine(r), 12, HealthViews.MUT, 400, 6); cap.setGravity(Gravity.CENTER); f.addView(cap, new LayoutParams(-1, -2));
                LayoutParams fp = new LayoutParams(dp(104), -2); fp.leftMargin = dp(8); top.addView(f, fp);
            }
            LayoutParams tp = new LayoutParams(-1, -2); tp.topMargin = dp(6); addView(top, tp);
            String pl = NightChest.pairLine(NightChest.pair(r, strapWin)); if (!pl.isEmpty()) addView(text(pl, 12, HealthViews.MUT, 400, 8));
            LayoutParams cp = new LayoutParams(-1, dp(NightChestArt.CHART_H)); cp.topMargin = dp(12);
            addView(new Art(getContext(), r, -1, "Breathing through the night, with your position under it"), cp);
            if (r.frame == NightChest.FRAME_NONE) addView(text(NightChest.NO_FIT, 13, HealthViews.INK, 400, 6));
            else {
                SpannableStringBuilder b = new SpannableStringBuilder();
                for (int p : NightChest.ORDER) {
                    int m = r.minutes(p); if (m == 0) continue;
                    if (b.length() > 0) b.append("    ");
                    int at = b.length(); b.append("\u25cf"); b.setSpan(new ForegroundColorSpan(NightChestArt.COL[p]), at, at + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    b.append(("\u00a0" + NightChest.WORDS[p] + "\u00a0" + NightChest.hm(m)).replace(' ', '\u00a0'));
                }
                TextView lg = text("", 13, HealthViews.INK, 400, 6); lg.setText(b); lg.setLineSpacing(0, 1.35f); addView(lg);
                addView(text(NightChest.turnsLine(r), 15, HealthViews.INK, 600, 8));
                if (r.frame == NightChest.FRAME_KEPT) addView(text(NightChest.KEPT, 12, HealthViews.MUT, 400, 6));
            }
            String cl = NightChest.coverLine(r); if (!cl.isEmpty()) addView(text(cl, 12, HealthViews.MUT, 400, 6));
            addView(text(NightChest.GAPS, 12, HealthViews.MUT, 400, 6));
            final TextView why = text(NightChest.WHY, 13, HealthViews.INK, 400, 12); why.setLineSpacing(0, 1.25f); why.setVisibility(GONE);
            final TextView tap = text(NightChest.TAP, 13, HealthViews.BLUE, 400, 10); tap.setMinHeight(dp(36)); addView(why); addView(tap);
            setOnClickListener(new OnClickListener() { @Override public void onClick(View v) { boolean open = why.getVisibility() != VISIBLE; why.setVisibility(open ? VISIBLE : GONE); tap.setText(open ? NightChest.TAP_CLOSE : NightChest.TAP); } });
            setVisibility(VISIBLE);
        }

        private TextView title() { TextView t = text(NightChest.TITLE, 11, HealthViews.MUT, 400, 0); t.setLetterSpacing(0.16f); return t; }
        private TextView text(String s, float sp, int col, int weight, float topDp) {
            TextView t = new TextView(getContext()); t.setText(s); t.setTextSize(sp); t.setTextColor(UxKit.muted(getContext(), col)); t.setTypeface(HealthViews.font(getContext(), weight)); t.setIncludeFontPadding(false);
            t.setPadding(0, dp(topDp), 0, 0); t.setLineSpacing(0, 1.2f); return t;
        }
    }

    /** One of NightChestArt's drawings: fig = the lying figure's position, -1 = the night's chart. */
    private static final class Art extends View implements NightChestArt.Pen {
        private final NightChest.Night r; private final int fig; private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); private final Path path = new Path(); private final RectF box = new RectF(); private Canvas cv;
        Art(Context c, NightChest.Night r, int fig, String say) { super(c); this.r = r; this.fig = fig; setContentDescription(say); }
        @Override protected void onDraw(Canvas canvas) {
            float d = getResources().getDisplayMetrics().density; cv = canvas; cv.save(); cv.scale(d, d);
            if (fig >= 0) NightChestArt.figure(this, fig); else NightChestArt.chart(this, getWidth() / d, r, TimeZone.getDefault(), UxKit.muted(getContext(), HealthViews.MUT));
            cv.restore(); cv = null;
        }
        @Override public void path(float[] q, float w, int c) {
            path.rewind(); path.moveTo(q[0], q[1]); for (int i = 2; i + 1 < q.length; i += 2) path.lineTo(q[i], q[i + 1]);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(w); p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeJoin(Paint.Join.ROUND); p.setColor(c); cv.drawPath(path, p);
        }
        @Override public void circle(float x, float y, float q, int c) { p.setStyle(Paint.Style.FILL); p.setColor(c); cv.drawCircle(x, y, q, p); }
        @Override public void rect(float l, float t, float q, float b, float rad, int c) { p.setStyle(Paint.Style.FILL); p.setColor(c); box.set(l, t, q, b); cv.drawRoundRect(box, rad, rad, p); }
        @Override public void text(String s, float x, float y, float size, int c, int al) { p.setStyle(Paint.Style.FILL); p.setColor(c); p.setTypeface(HealthViews.font(getContext(), 400)); p.setTextSize(size); p.setTextAlign(al < 0 ? Paint.Align.LEFT : al == 0 ? Paint.Align.CENTER : Paint.Align.RIGHT); cv.drawText(s, x, y, p); }
    }
}
