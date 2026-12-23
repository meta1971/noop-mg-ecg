package com.noop.mgecg;

// FILE VERSION 0.151.0 (23 Dec 2026): (MGLAB) NEW. The page 'Self-check' (You > Research and tests, and a line on a reading's Rhythm page): how the installed ECG analyser did on 200 public
// one-minute recordings with doctors' rhythm labels, a mark for each, its trace, and what changed since another version. The run is SelfCheck's; this page starts it only from his tap.

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class SelfCheckActivity extends Activity {
    private static final int BG = HealthViews.BG, INK = HealthViews.INK, MUT = HealthViews.MUT, CARD = HealthViews.CARD, BLUE = HealthViews.BLUE, GOLD = HealthViews.GOLD, ROSE = HealthViews.ROSE;
    private static final int GREY = 0xFF6E7B8C, FAINT = 0xFF2A323C;

    /** Everything the page shows, read on a worker thread and then only read. */
    private static final class Data {
        MglPack pack; Map<String, MglRun.Ans> mine = Collections.emptyMap(), before, ref; String head = "", beforeVersion = "", refVersion = "", error; long doneAt;
        SelfCheckModel.Counts c; List<SelfCheckModel.Change> changes = Collections.emptyList(), refChanges = Collections.emptyList();
    }

    private final Handler ui = new Handler(Looper.getMainLooper());
    private LinearLayout body; private ScrollView scroll; private TextView title;
    private Data d; private boolean loading, resumed, allChanges, allRef; private int shown = -1, listY; private String drawn = "", seen = "";
    private TextView progress; private ProgressBar bar; private final List<Grid> grids = new ArrayList<>();

    @Override protected void attachBaseContext(Context base) { super.attachBaseContext(UxKit.scaled(base)); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        try { getWindow().setStatusBarColor(BG); getWindow().setNavigationBarColor(BG); } catch (Throwable ignored) { }
        LinearLayout root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setBackgroundColor(BG); root.setFitsSystemWindows(true);
        LinearLayout top = new LinearLayout(this); top.setGravity(Gravity.CENTER_VERTICAL); top.setPadding(dp(12), dp(8), dp(12), dp(4));
        TextView back = text(this, "‹", 30, INK, 600); back.setGravity(Gravity.CENTER); back.setBackground(round(this, CARD, 24)); back.setContentDescription("Back"); HealthActivity.asButton(back);
        back.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { onBackPressed(); } });
        top.addView(back, new LinearLayout.LayoutParams(dp(48), dp(48)));
        title = text(this, "Self-check", 18, INK, 600); title.setPadding(dp(14), 0, 0, 0);
        top.addView(title, new LinearLayout.LayoutParams(0, -2, 1f));
        root.addView(top, new LinearLayout.LayoutParams(-1, -2));
        scroll = new ScrollView(this); body = new LinearLayout(this); body.setOrientation(LinearLayout.VERTICAL); body.setPadding(dp(12), dp(4), dp(12), dp(28));
        scroll.addView(body, new ScrollView.LayoutParams(-1, -2));
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));
        setContentView(root);
        body.addView(text(this, "Opening the recordings…", 13, MUT, 400), lp(-2, 10));
        if (b != null) shown = b.getInt("shown", -1);
    }
    @Override protected void onSaveInstanceState(Bundle b) { super.onSaveInstanceState(b); b.putInt("shown", shown); }
    @Override protected void onResume() { super.onResume(); resumed = true; load(); ui.removeCallbacks(tick); ui.postDelayed(tick, 500L); }
    @Override protected void onPause() { resumed = false; ui.removeCallbacks(tick); super.onPause(); }
    @Override protected void onDestroy() { ui.removeCallbacksAndMessages(null); super.onDestroy(); }
    @Override public void onBackPressed() {
        if (shown >= 0 && d != null) { shown = -1; draw(); final int y = listY; scroll.post(new Runnable() { @Override public void run() { scroll.scrollTo(0, y); } }); return; }
        super.onBackPressed();
    }

    private final Runnable tick = new Runnable() { @Override public void run() {
        if (!resumed || gone()) return;
        SelfCheck.Snap s = SelfCheck.snapshot();
        if (d != null && d.error == null) {
            if (SelfCheck.active() ? s.done != d.mine.size() : !seen.equals(s.state + s.text)) load();
            if (shown < 0) { if (!drawn.equals(state())) draw(); else if (progress != null) { progress.setText(s.text); bar.setProgress(s.done); } }
        }
        ui.postDelayed(this, 500L);
    } };
    private boolean gone() { return isFinishing() || isDestroyed(); }
    /** What decides which cards are there; the numbers inside a running card are changed in place. */
    private String state() { return SelfCheck.active() + " " + (SelfCheck.active() ? "" : SelfCheck.snapshot().state + SelfCheck.snapshot().text) + " " + (d != null && d.c != null && d.c.complete()) + " " + (d == null ? "" : d.head); }

    private void load() {
        if (loading) return;
        loading = true; { SelfCheck.Snap s = SelfCheck.snapshot(); seen = s.state + s.text; } final MglPack had = d == null ? null : d.pack; final Context app = getApplicationContext();
        new Thread(new Runnable() { @Override public void run() {
            final Data n = new Data();
            try {
                n.pack = had != null ? had : SelfCheck.pack(app);
                File f = SelfCheck.mine(app); n.head = MglRun.head(f);
                if (SelfCheckModel.samePack(n.head, n.pack.sha8)) { n.mine = MglRun.read(f); n.doneAt = f.lastModified(); } else n.head = "";
                n.c = SelfCheckModel.count(n.pack, n.mine);
                File o = SelfCheck.older(app, n.pack);
                n.before = o != null ? MglRun.read(o) : SelfCheckModel.packRef(n.pack);
                n.beforeVersion = o != null ? SelfCheckModel.headVersion(MglRun.head(o)) : n.pack.field("ref_app");
                String rt = SelfCheck.refText(app); String rh = rt.startsWith("# ") ? rt.substring(2, Math.max(2, rt.indexOf('\n'))) : "";
                if (SelfCheckModel.samePack(rh, n.pack.sha8)) { n.ref = MglRun.parse(rt); n.refVersion = SelfCheckModel.headVersion(rh); }
                if (n.c.complete()) {
                    n.changes = SelfCheckModel.changes(n.pack, n.before, n.mine);
                    if (n.ref != null) n.refChanges = SelfCheckModel.changes(n.pack, n.ref, n.mine);
                }
            } catch (Throwable t) { n.error = t instanceof java.io.IOException && t.getMessage() != null ? t.getMessage() : t.getClass().getSimpleName(); }
            ui.post(new Runnable() { @Override public void run() {
                loading = false; if (gone()) return;
                d = n;
                if (shown >= 0 && n.error == null && shown < n.pack.recs.size()) { if (!drawn.equals("rec " + shown)) draw(); return; }
                if (!drawn.equals(state())) draw(); else for (Grid g : grids) g.set(n);
            } });
        } }, "selfcheck-load").start();
    }

    // ------------------------------------------------------------------ the page

    private void draw() {
        body.removeAllViews(); grids.clear(); progress = null; bar = null;
        if (d == null) return;
        if (d.error != null) { shown = -1; drawn = state(); body.addView(text(this, "The recordings could not be opened: " + d.error + ".", 14, ROSE, 400), lp(-1, 12)); return; }
        if (shown >= 0 && shown < d.pack.recs.size()) { drawn = "rec " + shown; drawRec(shown); return; }
        shown = -1; drawn = state(); title.setText("Self-check");
        boolean on = SelfCheck.active(), full = !on && d.c.complete(); SelfCheck.Snap s = SelfCheck.snapshot(); String v = SelfCheck.version();
        para(body, "The app runs its own ECG analyser on " + d.c.all + " public one-minute recordings that doctors have labelled: " + d.c.af + " with AF (atrial fibrillation), " + d.c.notAf + " without. You see what it got right and wrong.", 14, INK, 6);

        LinearLayout r = card(); r.addView(caps("VERSION " + v + ", ON THIS PHONE"));
        if (on) {
            progress = text(this, s.text, 20, INK, 600); r.addView(progress, lp(-1, 6));
            bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal); bar.setMax(d.c.all); bar.setProgress(s.done); bar.setProgressTintList(ColorStateList.valueOf(BLUE));
            r.addView(bar, lp(-1, 6));
            para(r, "You can leave this page. It waits while a reading, a lead run, a pull, a capture or an export runs, while the battery is under " + SelfCheckModel.LOW_BATTERY + " % or the phone is warm.", 12.5f, MUT, 6);
            r.addView(pill("Stop", 0x1AFFFFFF, INK, new View.OnClickListener() { @Override public void onClick(View x) { SelfCheck.stop(); ((TextView) x).setText("Stopping…"); x.setEnabled(false); } }), lp(-1, 12));
        } else {
            if (full) r.addView(text(this, "Done " + new java.text.SimpleDateFormat("d MMM, HH:mm", Locale.UK).format(new java.util.Date(d.doneAt)), 20, INK, 600), lp(-1, 6));
            else {
                r.addView(text(this, d.c.done > 0 ? d.c.done + " of " + d.c.all + " done" : "Not checked yet", 20, INK, 600), lp(-1, 6));
                if (d.c.done == 0) para(r, "Version " + v + " is new on this phone. Run the check to see how it does and whether its answers changed.", 13, MUT, 4);
            }
            if (!s.text.isEmpty()) para(r, s.text, 13, s.state == SelfCheck.FAILED ? ROSE : MUT, 4);
            if (d.c.failed > 0) para(r, d.c.failed + (d.c.failed == 1 ? " recording" : " recordings") + " could not be run. They count as left open.", 13, GOLD, 4);
            r.addView(pill(full ? "Run again" : d.c.done > 0 ? "Continue" : "Start", full ? 0x1AFFFFFF : BLUE, full ? INK : 0xFF05131E, new View.OnClickListener() { @Override public void onClick(View x) { x.setEnabled(false); SelfCheck.start(SelfCheckActivity.this); draw(); } }), lp(-1, 12));
            para(r, "It can take several minutes and runs only on this phone. Your own readings, your usual and Trends are not touched.", 12.5f, MUT, 8);
        }
        body.addView(r, lp(-1, 12));

        group(true, full); group(false, full);
        if (!full) para(body, "The counts show when all " + d.c.all + " are done.", 13, MUT, 10);
        para(body, SelfCheckModel.COUNTS_NOTE, 14, INK, 14);

        if (full) {
            LinearLayout c = card(); c.addView(caps("WHAT CHANGED"));
            c.addView(text(this, SelfCheckModel.compareHead(d.changes.size(), d.c.all, d.beforeVersion), 20, d.changes.isEmpty() ? INK : GOLD, 600), lp(-1, 6));
            list(c, d.changes, false);
            if (d.ref != null) {
                para(c, d.refChanges.isEmpty() ? "This phone gives the same " + d.c.all + " answers as the test made when version " + d.refVersion + " was built."
                        : d.refChanges.size() + (d.refChanges.size() == 1 ? " answer" : " answers") + " on this phone differ from the test made when version " + d.refVersion + " was built:", 13, d.refChanges.isEmpty() ? MUT : GOLD, 12);
                list(c, d.refChanges, true);
            }
            body.addView(c, lp(-1, 14));
        }

        LinearLayout q = card(); q.addView(caps("WHERE THE RECORDINGS COME FROM"));
        para(q, d.pack.field("attribution") + ".", 13, INK, 6);
        para(q, "Source: " + d.pack.field("source") + "\nDOI: " + d.pack.field("doi") + "\nLicence: " + d.pack.field("licence") + "\nChanges made: " + d.pack.field("changes") + ".", 12.5f, MUT, 6);
        para(q, "They are another device's recordings of other people. The strap's signal from your wrist can be easier or harder to read.", 12.5f, MUT, 6);
        body.addView(q, lp(-1, 14));
    }

    private void group(boolean af, boolean full) {
        SelfCheckModel.Counts k = d.c; LinearLayout c = card();
        c.addView(caps(af ? k.af + " WITH AF" : k.notAf + " WITHOUT AF"));
        if (full) {
            LinearLayout row = new LinearLayout(this);
            row.addView(stat(af ? k.found : k.falseAlarm, af ? "called AF-like" : k.falseAlarm == 1 ? "false alarm" : "false alarms", af ? BLUE : ROSE), new LinearLayout.LayoutParams(0, -2, 1f));
            row.addView(stat(af ? k.afOpen : k.notOpen, "left open", GOLD), new LinearLayout.LayoutParams(0, -2, 1f));
            row.addView(stat(af ? k.missed : k.quiet, af ? "missed" : "not called AF-like", af ? ROSE : INK), new LinearLayout.LayoutParams(0, -2, 1f));
            c.addView(row, lp(-1, 6));
        }
        Grid g = new Grid(this, af, new Pick() { @Override public void picked(int i) { listY = scroll.getScrollY(); shown = i; draw(); scroll.scrollTo(0, 0); } });
        g.set(d); grids.add(g); c.addView(g, lp(-1, 10));
        LinearLayout lg = new LinearLayout(this); lg.setOrientation(LinearLayout.VERTICAL);
        if (af) { key(lg, SelfCheckModel.FOUND, "called AF-like"); key(lg, SelfCheckModel.OPEN, "left open: Inconclusive or Not judged"); key(lg, SelfCheckModel.MISSED, "missed: another word, such as Regular"); }
        else { key(lg, SelfCheckModel.FALSE_ALARM, "false alarm: called AF-like"); key(lg, SelfCheckModel.OPEN, "left open: Inconclusive or Not judged"); key(lg, SelfCheckModel.QUIET, "not called AF-like"); }
        c.addView(lg, lp(-1, 8));
        para(c, "Tap a mark to see that recording.", 12.5f, MUT, 6);
        body.addView(c, lp(-1, 14));
    }
    private void key(LinearLayout to, int kind, String s) {
        LinearLayout l = new LinearLayout(this); l.setGravity(Gravity.CENTER_VERTICAL);
        l.addView(new Mark(this, kind), new LinearLayout.LayoutParams(dp(18), dp(18)));
        TextView t = text(this, s, 12.5f, MUT, 400); t.setPadding(dp(8), 0, 0, 0); l.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
        to.addView(l, lp(-1, 4));
    }
    private void list(LinearLayout c, final List<SelfCheckModel.Change> l, final boolean ref) {
        int n = (ref ? allRef : allChanges) ? l.size() : Math.min(8, l.size());
        for (int i = 0; i < n; i++) {
            final int at = l.get(i).index; TextView t = text(this, SelfCheckModel.changeLine(d.pack, l.get(i)) + "  ›", 13, INK, 400);
            t.setMinHeight(dp(48)); t.setGravity(Gravity.CENTER_VERTICAL); t.setPadding(0, dp(6), 0, dp(6)); HealthActivity.asButton(t);
            t.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { listY = scroll.getScrollY(); shown = at; draw(); scroll.scrollTo(0, 0); } });
            c.addView(t, lp(-1, 2));
        }
        if (n < l.size()) c.addView(pill("Show all " + l.size(), 0x1AFFFFFF, INK, new View.OnClickListener() { @Override public void onClick(View v) { if (ref) allRef = true; else allChanges = true; draw(); } }), lp(-1, 8));
    }

    // ------------------------------------------------------------------ one recording

    private void drawRec(final int i) {
        MglPack.Rec r = d.pack.recs.get(i); MglRun.Ans a = d.mine.get(r.id); int k = SelfCheckModel.kind(r.label, a);
        title.setText("Recording " + r.id);
        TextView own = text(this, SelfCheckModel.NOT_YOURS, 15, 0xFF05131E, 600); own.setGravity(Gravity.CENTER); own.setPadding(dp(10), dp(10), dp(10), dp(10)); own.setBackground(round(this, GOLD, 14));
        body.addView(own, lp(-1, 8));
        LinearLayout c = card();
        c.addView(caps("THE DOCTORS' LABEL")); c.addView(text(this, SelfCheckModel.label(r.label), 20, INK, 600), lp(-1, 4));
        TextView h = caps("THE APP'S WORD, VERSION " + SelfCheck.version()); c.addView(h, lp(-1, 14));
        c.addView(text(this, SelfCheckModel.word(a), 24, colour(k), 600), lp(-1, 4));
        if (a != null) para(c, "Heart rate it gave: " + SelfCheckModel.rate(a), 13, MUT, 2);
        para(c, SelfCheckModel.kindText(k), 14, INK, 8);
        body.addView(c, lp(-1, 12));
        LinearLayout t = card(); int rows = (r.n + 10 * r.fs - 1) / (10 * r.fs);
        t.addView(caps("THE RECORDING, 10 SECONDS A ROW"));
        try { t.addView(new Trace(this, SelfCheckModel.trace(d.pack.uv(r), r.fs), r.fs, rows), new LinearLayout.LayoutParams(-1, dp(62 * rows))); } catch (Throwable e) { para(t, "This trace could not be drawn.", 13, MUT, 6); }
        para(t, "First lead of a public recording. For the drawing the slow drift is taken out. The bar at the left is 1 millivolt.", 12, MUT, 8);
        body.addView(t, lp(-1, 12));
        LinearLayout nav = new LinearLayout(this); int n = d.pack.recs.size();
        LinearLayout.LayoutParams left = new LinearLayout.LayoutParams(0, -2, 1f), right = new LinearLayout.LayoutParams(0, -2, 1f); right.leftMargin = dp(10);
        nav.addView(step("‹  Previous", i - 1, i > 0), left); nav.addView(step("Next  ›", i + 1, i < n - 1), right);
        body.addView(nav, lp(-1, 14));
        para(body, SelfCheckModel.COUNTS_NOTE, 12.5f, MUT, 14);
    }
    private View step(String s, final int to, boolean can) {
        View v = pill(s, 0x1AFFFFFF, can ? INK : GREY, new View.OnClickListener() { @Override public void onClick(View x) { shown = to; draw(); scroll.scrollTo(0, 0); } });
        v.setEnabled(can); return v;
    }

    // ------------------------------------------------------------------ drawing

    static int colour(int k) { return k == SelfCheckModel.FOUND ? BLUE : k == SelfCheckModel.OPEN ? GOLD : k == SelfCheckModel.MISSED || k == SelfCheckModel.FALSE_ALARM ? ROSE : k == SelfCheckModel.QUIET ? INK : MUT; }

    /** One mark; each kind has its own shape, so colour is never the only sign. */
    static void mark(Canvas cv, Paint p, Path path, int k, float x, float y, float r) {
        p.setStrokeWidth(r * 0.36f); p.setStrokeCap(Paint.Cap.ROUND);
        switch (k) {
            case SelfCheckModel.FOUND: p.setStyle(Paint.Style.FILL); p.setColor(BLUE); cv.drawCircle(x, y, r, p); break;
            case SelfCheckModel.OPEN: p.setStyle(Paint.Style.STROKE); p.setColor(GOLD); cv.drawCircle(x, y, r * 0.82f, p); break;
            case SelfCheckModel.MISSED: p.setStyle(Paint.Style.STROKE); p.setColor(ROSE); cv.drawLine(x - r * 0.75f, y - r * 0.75f, x + r * 0.75f, y + r * 0.75f, p); cv.drawLine(x - r * 0.75f, y + r * 0.75f, x + r * 0.75f, y - r * 0.75f, p); break;
            case SelfCheckModel.FALSE_ALARM: p.setStyle(Paint.Style.FILL); p.setColor(ROSE); path.reset(); path.moveTo(x, y - r); path.lineTo(x + r, y + r * 0.8f); path.lineTo(x - r, y + r * 0.8f); path.close(); cv.drawPath(path, p); break;
            case SelfCheckModel.QUIET: p.setStyle(Paint.Style.FILL); p.setColor(GREY); cv.drawCircle(x, y, r * 0.62f, p); break;
            default: p.setStyle(Paint.Style.FILL); p.setColor(FAINT); cv.drawCircle(x, y, r * 0.62f, p);
        }
    }
    private static final class Mark extends View {
        private final int kind; private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); private final Path path = new Path();
        Mark(Context c, int k) { super(c); kind = k; }
        @Override protected void onDraw(Canvas cv) { mark(cv, p, path, kind, getWidth() / 2f, getHeight() / 2f, Math.min(getWidth(), getHeight()) * 0.34f); }
    }

    interface Pick { void picked(int index); }

    /** The marks of one label, ten a row. */
    static final class Grid extends View {
        private final boolean af; private final Pick pick; private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); private final Path path = new Path();
        private int[] at = new int[0], kind = new int[0];
        Grid(Context c, boolean af, Pick pick) { super(c); this.af = af; this.pick = pick; setClickable(true); }
        void set(Data d) {
            int[] all = SelfCheckModel.kinds(d.pack, d.mine); int n = 0, k = 0;
            for (MglPack.Rec r : d.pack.recs) if (SelfCheckModel.AF.equals(r.label) == af) n++;
            int[] a = new int[n], b = new int[n];
            for (int i = 0; i < all.length; i++) if (SelfCheckModel.AF.equals(d.pack.recs.get(i).label) == af) { a[k] = i; b[k++] = all[i]; }
            boolean size = n != at.length; at = a; kind = b;
            setContentDescription(n + " recordings " + (af ? "with" : "without") + " AF, one mark each. Tap opens one; Next and Previous there go through all.");
            if (size) requestLayout();
            invalidate();
        }
        private float cell() { return HealthViews.dp(getContext(), 30); }
        @Override protected void onMeasure(int w, int h) { setMeasuredDimension(MeasureSpec.getSize(w), (int) (cell() * ((at.length + SelfCheckModel.COLS - 1) / SelfCheckModel.COLS))); }
        @Override protected void onDraw(Canvas cv) {
            float cw = getWidth() / (float) SelfCheckModel.COLS, ch = cell(), r = Math.min(cw, ch) * 0.3f;
            for (int i = 0; i < at.length; i++) mark(cv, p, path, kind[i], (i % SelfCheckModel.COLS + 0.5f) * cw, (i / SelfCheckModel.COLS + 0.5f) * ch, r);
        }
        private float tx, ty;
        @Override public boolean onTouchEvent(MotionEvent e) { tx = e.getX(); ty = e.getY(); return super.onTouchEvent(e); }
        @Override public boolean performClick() {
            super.performClick();
            int i = SelfCheckModel.hit(tx, ty, getWidth(), cell(), at.length); if (i < 0 && at.length > 0 && tx == 0f && ty == 0f) i = 0;      // a click without a touch (TalkBack): the first recording
            if (i >= 0) pick.picked(at[i]);
            return true;
        }
    }

    /** The recording, ten seconds a row, all rows on one height scale, a 1 mV bar at the left of the first. */
    static final class Trace extends View {
        private final float[] y; private final int fs, rows; private final float half; private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); private final Path path = new Path(); private int builtW, builtH;
        Trace(Context c, float[] y, int fs, int rows) { super(c); this.y = y; this.fs = fs; this.rows = Math.max(1, rows); half = SelfCheckModel.half(y); setContentDescription("ECG trace of a public recording"); }
        @Override protected void onDraw(Canvas cv) {
            int w = getWidth(), h = getHeight(); if (w <= 0 || h <= 0) return;
            float left = HealthViews.dp(getContext(), 10), rh = h / (float) rows, amp = rh * 0.46f, px = (w - left) / (10f * fs); float one = HealthViews.dp(getContext(), 1);
            p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.BUTT);
            p.setColor(0x14FFFFFF); p.setStrokeWidth(one);
            for (int s = 0; s <= 10; s++) cv.drawLine(left + s * fs * px, 0, left + s * fs * px, h, p);
            for (int k = 1; k < rows; k++) cv.drawLine(left, k * rh, w, k * rh, p);
            if (builtW != w || builtH != h) {
                builtW = w; builtH = h; path.reset();
                for (int i = 0; i < y.length; i++) {
                    int row = i / (10 * fs), in = i % (10 * fs); float x = left + in * px, yy = (row + 0.5f) * rh - Math.max(-1f, Math.min(1f, y[i] / half)) * amp;
                    if (in == 0) path.moveTo(x, yy); else path.lineTo(x, yy);
                }
            }
            p.setColor(INK); p.setStrokeWidth(one * 1.1f); p.setStrokeJoin(Paint.Join.ROUND); cv.drawPath(path, p);
            float mv = Math.min(rh, 1000f / half * amp); p.setColor(BLUE); p.setStrokeWidth(one * 2.5f); cv.drawLine(one * 3, (rh + mv) / 2f, one * 3, (rh - mv) / 2f, p);
        }
    }

    // ------------------------------------------------------------------ small helpers

    private int dp(float v) { return (int) (HealthViews.dp(this, v) + 0.5f); }
    private LinearLayout card() { LinearLayout c = new LinearLayout(this); c.setOrientation(LinearLayout.VERTICAL); c.setPadding(dp(16), dp(14), dp(16), dp(14)); c.setBackground(round(this, CARD, 22)); return c; }
    private TextView caps(String s) { TextView t = text(this, s, 11, MUT, 600); t.setLetterSpacing(0.1f); return t; }
    private void para(LinearLayout to, String s, float sp, int col, int top) { TextView t = text(this, s, sp, col, 400); t.setLineSpacing(0, 1.2f); to.addView(t, lp(-1, top)); }
    private View stat(int n, String s, int col) {
        LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL);
        l.addView(text(this, String.valueOf(n), 40, col, 600)); TextView t = text(this, s, 12.5f, INK, 400); t.setPadding(0, 0, dp(6), 0); l.addView(t); return l;
    }
    private LinearLayout.LayoutParams lp(int w, int top) { LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(w, -2); l.topMargin = dp(top); return l; }
    private View pill(String s, int bg, int fg, View.OnClickListener l) { return pill(this, s, bg, fg, l); }

    private static TextView text(Context c, String s, float sp, int color, int weight) {
        TextView t = new TextView(c); t.setText(s); t.setTextSize(sp); t.setTextColor(UxKit.muted(c, color));
        try { t.setTypeface(HealthViews.font(c, weight)); } catch (Throwable e) { t.setTypeface(weight >= 600 ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT); }
        return t;
    }
    private static GradientDrawable round(Context c, int color, float r) { GradientDrawable g = new GradientDrawable(); g.setColor(color); g.setCornerRadius(HealthViews.dp(c, r)); return g; }
    private static View pill(Context c, String s, int bg, int fg, View.OnClickListener l) {
        TextView t = text(c, s, 14, fg, 600); t.setGravity(Gravity.CENTER); t.setMinHeight((int) HealthViews.dp(c, 48)); t.setBackground(round(c, bg, 24)); HealthActivity.asButton(t); t.setOnClickListener(l); return t;
    }
    private static LinearLayout.LayoutParams gap(Context c, float top) { LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(-1, -2); l.topMargin = (int) HealthViews.dp(c, top); return l; }
    private static void open(Context c) { try { c.startActivity(new Intent(c, SelfCheckActivity.class)); } catch (Throwable ignored) { } }

    /** The rows under You > Research and tests. */
    static void addRow(final Context c, ViewGroup to) {
        to.addView(text(c, "SELF-CHECK", 11f, MUT, 700), gap(c, 16));
        TextView t = text(c, "Runs the app's own ECG analyser on 200 public recordings with doctors' labels and shows what it got right, left open and got wrong.", 12.5f, MUT, 400); t.setLineSpacing(0, 1.2f);
        to.addView(t, gap(c, 6));
        to.addView(pill(c, "Open self-check", 0x1A2FA8F0, BLUE, new View.OnClickListener() { @Override public void onClick(View v) { open(c); } }), gap(c, 8));
    }
    /** The line beside 'Confidence' on a reading's Rhythm page. */
    static View link(final Context c) {
        TextView t = text(c, "How this app did on 200 public recordings  ›", 13, BLUE, 600); t.setMinHeight((int) HealthViews.dp(c, 48)); t.setGravity(Gravity.CENTER_VERTICAL); HealthActivity.asButton(t);
        t.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { open(c); } });
        return t;
    }
}
