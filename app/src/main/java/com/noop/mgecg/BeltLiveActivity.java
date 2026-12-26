package com.noop.mgecg;

// FILE VERSION 0.155.0 (25 Dec 2026): (BELTLIVE) NEW. The page 'Belt live': the chest belt's ECG as it comes in, opened from the belt row on Today and on the ECG tab. Three panels (tabs or a swipe): Trace, Numbers,
//   Moments. Everything is drawn by BeltLiveArt; the plain views on top are the touch areas and what a screen reader says. The trace is a small View of its own, drawn about 28 times a second and only while it
//   is on the screen. Nothing here talks to the belt. NOT RUN ON A DEVICE.

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class BeltLiveActivity extends Activity {
    static void open(Context c) { c.startActivity(new Intent(c, BeltLiveActivity.class)); }

    private final Handler ui = new Handler(Looper.getMainLooper());
    private FrameLayout root; private Still still; private Trace trace; private ScrollView list; private LinearLayout rows; private float k = 1, f = 1; private int w, h, panel; private BeltLiveArt.Page g;
    private BeltLiveArt.Data d = new BeltLiveArt.Data(); private BeltMoment kept; private boolean shown;
    private final List<View> touch = new ArrayList<View>();

    @Override protected void attachBaseContext(Context base) { super.attachBaseContext(UxKit.scaled(base)); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b); if (CopyB.B) { finish(); return; }
        try { getWindow().setStatusBarColor(BeltLiveArt.BG); getWindow().setNavigationBarColor(BeltLiveArt.BG); } catch (Throwable ignored) { }
        k = getResources().getDisplayMetrics().density; f = Math.max(1, getResources().getConfiguration().fontScale);
        root = new FrameLayout(this) { @Override protected void onSizeChanged(int a, int c, int e, int j) { super.onSizeChanged(a, c, e, j); post(new Runnable() { @Override public void run() { build(); } }); } };
        root.setBackgroundColor(BeltLiveArt.BG); root.setFitsSystemWindows(true); setContentView(root);
    }

    // ------------------------------------------------------------------ the loop: the engine on its own thread, only while the page is seen
    private final Runnable loop = new Runnable() { long last, ecgAt; @Override public void run() {
        if (!shown) return; final Context app = getApplicationContext(); long t = SystemClock.uptimeMillis();
        try {
            if (PolarH10.wanted && PolarH10.readingsOnly && t - ecgAt > 10000L) { ecgAt = t; PolarH10.keepEcgFor(45000L); }
            BeltLiveRead.pump(app); if (t - last > 500L) { last = t; final BeltLiveArt.Data q = BeltLiveRead.data(app); ui.post(new Runnable() { @Override public void run() { show(q); } }); }
        } catch (Throwable ignored) { }
        BeltLiveRead.thread().postDelayed(this, 130L);
    } };
    @Override protected void onResume() { super.onResume(); if (root == null) return; shown = true; used = SystemClock.uptimeMillis(); BeltLiveRead.page = true; BeltLiveRead.thread().removeCallbacks(loop); BeltLiveRead.thread().post(loop); if (trace != null) trace.go(); getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); if (panel == 2) load(); }
    @Override protected void onPause() { super.onPause(); if (root == null) return; shown = false; BeltLiveRead.page = false; BeltLiveRead.thread().removeCallbacks(loop); getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); BeltLiveRead.tick(getApplicationContext()); }
    @Override public void onBackPressed() { if (kept != null) { kept = null; to(2); } else super.onBackPressed(); }

    private long used = SystemClock.uptimeMillis();
    /** Not touched for 10 minutes: the screen may go off, so a page left open overnight does not empty the battery the recording needs. */
    @Override public void onUserInteraction() { super.onUserInteraction(); used = SystemClock.uptimeMillis(); if (shown) getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); }
    private int noted; private void show(BeltLiveArt.Data q) {
        if (SystemClock.uptimeMillis() - used > 600000L) getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); d = q; if (still == null) return; still.invalidate(); if (panel == 2 && (q.note.isEmpty() ? 0 : 1) != noted) { noted = q.note.isEmpty() ? 0 : 1; load(); }
        if (panel == 0) still.setContentDescription("Heart rate " + (q.hr > 0 ? String.valueOf(q.hr) : "not known") + ". " + (q.fast ? "A fast run now. " : "") + BeltLiveArt.state(q) + ". " + q.early60 + " early beats and " + q.marked60 + " moments in the last hour. " + BeltMoment.ALARM);
        else if (panel == 1) still.setContentDescription("Heart rate " + (q.hr > 0 ? String.valueOf(q.hr) : "not known") + ". HRV " + (Double.isNaN(q.hrv) ? "not known" : Math.round(q.hrv) + " milliseconds") + ". Breaths a minute " + (Double.isNaN(q.breath) ? "not clear" : String.valueOf(Math.round(q.breath))) + ". " + q.lie);
    }

    // ------------------------------------------------------------------ views
    private void build() {
        w = root.getWidth() - root.getPaddingLeft() - root.getPaddingRight(); h = root.getHeight() - root.getPaddingTop() - root.getPaddingBottom(); if (w < 100 || h < 100) return;
        root.removeAllViews(); touch.clear(); Pen p = new Pen(this); g = new BeltLiveArt.Page(p, w / k, h / k, f);
        still = new Still(this); root.addView(still, new FrameLayout.LayoutParams(-1, -1)); trace = new Trace(this); at(trace, g.trace);
        list = new ScrollView(this); rows = new LinearLayout(this); rows.setOrientation(LinearLayout.VERTICAL); rows.setPadding(px(12), 0, px(12), px(20)); list.addView(rows, new FrameLayout.LayoutParams(-1, -2)); FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-1, h - px(g.body.t)); lp.topMargin = px(g.body.t); root.addView(list, lp);
        to(kept != null ? 3 : panel); trace.go();
    }
    private int px(float v) { return Math.round(v * k); }
    private void at(View v, BeltLiveArt.Box b) { FrameLayout.LayoutParams l = new FrameLayout.LayoutParams(px(b.w()), px(b.h())); l.leftMargin = px(b.l); l.topMargin = px(b.t); root.addView(v, l); }
    private void key(BeltLiveArt.Box b, String say, View.OnClickListener l) { View v = new View(this); v.setContentDescription(say); v.setOnClickListener(l); HealthActivity.asButton(v); at(v, b); touch.add(v); }

    /** 0 trace, 1 numbers, 2 moments, 3 a kept moment. */
    private void to(int n) {
        panel = n; if (g == null) return; if (n != 3) kept = null; for (View v : touch) root.removeView(v); touch.clear(); trace.setVisibility(n == 0 || n == 3 ? View.VISIBLE : View.GONE); list.setVisibility(n == 2 ? View.VISIBLE : View.GONE); trace.back = 0; trace.end = Double.NaN; trace.z.mid = Double.NaN;
        key(g.back, "Back", new View.OnClickListener() { @Override public void onClick(View v) { onBackPressed(); } });
        if (n != 3) for (int i = 0; i < 3; i++) { final int q = i; key(g.tab[i], BeltLiveArt.TABS[i] + (i == n ? ", shown now" : ""), new View.OnClickListener() { @Override public void onClick(View v) { to(q); } }); }
        if (n == 0) key(g.mark, BeltLiveArt.MARK, new View.OnClickListener() { @Override public void onClick(View v) { mark(); } });
        if (n == 3) { trace.end = kept.from + 4; key(g.mark, "Share this moment. " + BeltLiveArt.SAVED, new View.OnClickListener() { @Override public void onClick(View v) { if (kept != null) share(kept); } }); still.setContentDescription(kept.line() + " " + BeltLiveArt.SAVED + " " + BeltMoment.ALARM); }
        if (n == 2) load(); trace.go(); still.invalidate();
    }

    private void mark() {
        final BeltLive.Event e = BeltLiveRead.mark(); if (e == null) { Toast.makeText(this, "The belt sends nothing now, so there is nothing to mark.", Toast.LENGTH_LONG).show(); return; }
        final Context app = getApplicationContext(); final EditText t = new EditText(this); t.setHint("A word, if you like"); t.setSingleLine(true); FrameLayout b = new FrameLayout(this); b.setPadding(px(20), 0, px(20), 0); b.addView(t);
        new AlertDialog.Builder(this).setTitle("Marked").setMessage("A minute before and a minute after are kept.").setView(b).setNegativeButton("No word", null).setPositiveButton("Keep the word", new DialogInterface.OnClickListener() { @Override public void onClick(DialogInterface i, int q) { String s = t.getText().toString(); if (!s.trim().isEmpty()) BeltLiveRead.word(app, e, s); } }).show();
    }

    private void load() {
        final Context app = getApplicationContext(); BeltLiveRead.thread().post(new Runnable() { @Override public void run() { final List<BeltMoment> l = BeltLiveRead.list(app, 30); ui.post(new Runnable() { @Override public void run() { if (panel == 2 && rows != null) try { fill(l); } catch (Throwable ignored) { } } }); } });
    }
    private void fill(List<BeltMoment> l) {
        rows.removeAllViews(); if (!d.note.isEmpty()) rows.addView(text(d.note, BeltLiveArt.LINE)); if (l.isEmpty()) rows.addView(text(BeltLiveArt.EMPTY, BeltLiveArt.INK)); rows.addView(text(BeltMoment.ALARM, BeltLiveArt.MUT)); if (!l.isEmpty()) rows.addView(text(BeltLiveArt.SAVED, BeltLiveArt.INK));
        for (final BeltMoment m : l) {
            final Pen p = new Pen(this); final float rw = (w - px(24)) / k; FrameLayout r = new FrameLayout(this); View v = new View(this) { @Override protected void onDraw(Canvas c) { int n = c.save(); try { p.on(c, k); BeltLiveArt.row(p, rw, f, m, when(m)); p.off(); } catch (Throwable ignored) { c.restoreToCount(n); } } };
            v.setContentDescription(when(m) + ". " + m.line() + " Tap to open."); v.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View q) { kept = m; to(3); } }); r.addView(v, new FrameLayout.LayoutParams(-1, -1));
            BeltLiveArt.Box b = BeltLiveArt.share(p, rw, f); View s = new View(this); s.setContentDescription("Share " + when(m)); HealthActivity.asButton(s); s.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View q) { share(m); } }); FrameLayout.LayoutParams q = new FrameLayout.LayoutParams(px(b.w()), px(b.h())); q.leftMargin = px(b.l); q.topMargin = px(b.t); r.addView(s, q);
            rows.addView(r, new LinearLayout.LayoutParams(-1, px(BeltLiveArt.rowH(f))));
        }
        if (l.size() == 30) rows.addView(text("The 30 newest are shown. Older ones are kept too: they are in the export.", BeltLiveArt.MUT));
        final TextView b = text("", BeltLiveArt.INK); b.setMinHeight(px(52)); b.setGravity(Gravity.CENTER_VERTICAL); buzz(b); HealthActivity.asButton(b); b.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { BeltLiveRead.setBuzz(getApplicationContext(), !BeltLiveRead.buzz(getApplicationContext())); buzz(b); } }); rows.addView(b);
    }
    private void buzz(TextView t) { t.setText(BeltLiveArt.BUZZ + ": " + (BeltLiveRead.buzz(getApplicationContext()) ? "ON. It can come late or not at all, so do not rely on it." : "OFF")); }
    private TextView text(String s, int col) { TextView t = new TextView(this); t.setText(s); t.setTextSize(15); t.setTextColor(col); t.setTypeface(HealthViews.font(this, 400)); t.setLineSpacing(0, 1.25f); t.setPadding(px(4), px(10), px(4), px(10)); return t; }
    static String when(BeltMoment m) { return new SimpleDateFormat("EEE d MMM HH:mm:ss", Locale.UK).format(new Date(m.whenMs)); }

    /** A picture of the moment, saved in Download/MGreports and offered to the share sheet. */
    private void share(final BeltMoment m) {
        BeltLiveRead.thread().post(new Runnable() { @Override public void run() {
            android.net.Uri u = null;
            try {
                float z = 2; Bitmap b = Bitmap.createBitmap((int) (BeltLiveArt.SHEET_W * z), (int) (BeltLiveArt.sheetH(m) * z), Bitmap.Config.ARGB_8888); Pen p = new Pen(BeltLiveActivity.this); p.on(new Canvas(b), z); BeltLiveArt.sheet(p, m, when(m)); p.off();
                android.content.ContentResolver cr = getContentResolver(); android.content.ContentValues v = new android.content.ContentValues(); v.put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, "MG_belt_moment_" + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.UK).format(new Date(m.whenMs)) + ".png"); v.put(android.provider.MediaStore.MediaColumns.MIME_TYPE, "image/png"); v.put(android.provider.MediaStore.MediaColumns.RELATIVE_PATH, "Download/" + ProReportMaker.FOLDER + "/"); v.put(android.provider.MediaStore.MediaColumns.IS_PENDING, 1);
                u = cr.insert(android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI, v); if (u != null) { OutputStream o = cr.openOutputStream(u); try { b.compress(Bitmap.CompressFormat.PNG, 100, o); } finally { o.close(); } android.content.ContentValues e = new android.content.ContentValues(); e.put(android.provider.MediaStore.MediaColumns.IS_PENDING, 0); cr.update(u, e, null, null); }
            } catch (Throwable t) { u = null; }
            final android.net.Uri r = u; ui.post(new Runnable() { @Override public void run() { if (isFinishing()) return; if (r == null) Toast.makeText(BeltLiveActivity.this, "The picture could not be made.", Toast.LENGTH_LONG).show(); else RunsZip.hand(BeltLiveActivity.this, Collections.singletonList(r), "image/png", "Share this moment"); } });
        } });
    }

    // ------------------------------------------------------------------ drawing
    private final class Still extends View {
        private final Pen p; private float x0, y0;
        Still(Context c) { super(c); p = new Pen(c); }
        @Override protected void onDraw(Canvas c) { int n = c.save(); try { draw155(c); } catch (Throwable ignored) { } c.restoreToCount(n); }      // this page shares the recorder's process: a drawing fault must never end a recording
        private void draw155(Canvas c) { if (g == null) return; p.on(c, k); if (panel == 3 && kept != null) { p.path(new float[] {36, 20, 26, 30, 36, 40}, 3, 2.4f, BeltLiveArt.INK); p.text(when(kept), 62, 37, Math.min(19 * f, 22), 600, BeltLiveArt.INK, -1); BeltLiveArt.kept(p, g, kept); } else { BeltLiveArt.top(p, g, panel, BeltLiveArt.TITLE); if (panel == 0) BeltLiveArt.trace(p, g, d); if (panel == 1) BeltLiveArt.numbers(p, g, d); } p.off(); }
        @Override public boolean onTouchEvent(MotionEvent e) {      // a swipe outside the trace turns to the next panel
            if (e.getAction() == MotionEvent.ACTION_DOWN) { x0 = e.getX(); y0 = e.getY(); return panel < 2; }
            if (e.getAction() == MotionEvent.ACTION_UP && panel < 2) { float a = e.getX() - x0; if (Math.abs(a) > 60 * k && Math.abs(a) > 2 * Math.abs(e.getY() - y0)) { if (a < 0) to(panel + 1); else if (panel > 0) to(panel - 1); } }
            return true;
        }
    }

    private final class Trace extends View {
        private final Pen p; private final BeltLiveArt.Buf b = new BeltLiveArt.Buf(); final BeltLiveArt.Scale z = new BeltLiveArt.Scale(); private final BeltLiveArt.Play play = new BeltLiveArt.Play(); private final List<float[]> bs = new ArrayList<float[]>(); private BeltLive was;
        double back, end = Double.NaN; private float x0, y0; private boolean moved;
        Trace(Context c) { super(c); p = new Pen(c); setContentDescription("The running trace. Drag to look back, up to 10 minutes."); }
        private final Runnable turn = new Runnable() { @Override public void run() { if (!shown || getVisibility() != VISIBLE || !isAttachedToWindow()) return; invalidate(); postDelayed(this, 35L); } };
        void go() { removeCallbacks(turn); post(turn); }

        @Override protected void onDraw(Canvas c) { int n = c.save(); try { draw155(c); } catch (Throwable ignored) { } c.restoreToCount(n); }
        private void draw155(Canvas c) {
            if (g == null) return; float q = getWidth() / k, r = getHeight() / k; p.on(c, k); bs.clear();
            if (panel == 3 && kept != null) {
                BeltMoment m = kept; double a = end - BeltLiveArt.SHOW, e = a + BeltLiveArt.SHOW / BeltLiveArt.HEAD; int n = 0; for (int i = 0; i < m.t.length && n < b.v.length; i++) if (m.t[i] >= a && m.t[i] < e) { b.t[n] = (float) (m.t[i] - a); b.v[n++] = m.v[i]; } b.n = n; for (int i = 0; i < m.bt.length; i++) if (m.bt[i] > a && m.bt[i] < e) bs.add(new float[] {(float) (m.bt[i] - a), m.bf[i]});
                BeltLiveArt.run(p, q, r, f, b, bs, a, z, -1, "No ECG here"); p.off(); return;
            }
            double a, now; synchronized (BeltLiveRead.LOCK) {
                BeltLive e = BeltLiveRead.eng; if (e != was) { was = e; play.head = Double.NaN; end = Double.NaN; back = 0; }
                now = play.at(SystemClock.uptimeMillis() / 1000.0, e.newest()); if (end > now) end = Double.NaN; boolean live = Double.isNaN(end); if (!live && now - end > BeltLiveArt.BACK_MAX) end = now - BeltLiveArt.BACK_MAX; double to = live ? now : end; back = live ? 0 : Math.max(0.01, now - end); a = to - BeltLiveArt.SHOW;
                b.n = Double.isNaN(to) ? 0 : e.window(a, live ? to : a + BeltLiveArt.SHOW / BeltLiveArt.HEAD, b.v, b.t); if (b.n > 0) for (BeltLive.Beat x : e.between(a, live ? to : a + BeltLiveArt.SHOW / BeltLiveArt.HEAD)) bs.add(new float[] {(float) (x.t - a), x.fast ? 2 : x.early ? 1 : 0});
            }
            BeltLiveArt.run(p, q, r, f, b, bs, Double.isNaN(a) ? 0 : a, z, back, back > 0 ? "No ECG here" : !d.why.isEmpty() ? d.why : PolarH10.wanted ? "Waiting for the belt" : "The belt is off");
            if (back > 0) { c.save(); c.translate(0, -g.trace.t * k); BeltLiveArt.liveButton(p, g, back); c.restore(); } p.off();
        }
        @Override public boolean onTouchEvent(MotionEvent e) {
            float x = e.getX(), y = e.getY();
            if (e.getAction() == MotionEvent.ACTION_DOWN) { x0 = x; y0 = y; moved = false; return true; }
            if (e.getAction() == MotionEvent.ACTION_MOVE) {
                if (!moved && Math.abs(x - x0) < 8 * k) return true; if (!moved) { moved = true; x0 = x; } double s = (x - x0) / (getWidth() * BeltLiveArt.HEAD / BeltLiveArt.SHOW); x0 = x;
                if (panel == 3 && kept != null) { double z0 = kept.t.length == 0 ? 0 : kept.t[kept.t.length - 1]; end = Math.max(BeltLiveArt.SHOW, Math.min(z0, end - s)); }
                else if (!Double.isNaN(play.head)) { double to = (Double.isNaN(end) ? play.head : end) - s; end = to >= play.head - 0.05 ? Double.NaN : to; }
                return true;
            }
            if (e.getAction() == MotionEvent.ACTION_UP && !moved && panel == 0 && back > 0 && g.live.in((x / k), y / k + g.trace.t)) { performClick(); }
            return true;
        }
        @Override public boolean performClick() { super.performClick(); end = Double.NaN; return true; }      // back to live
    }

    /** BeltLiveArt's pen on a Canvas. */
    private static final class Pen implements BeltLiveArt.Pen {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); private final Path q = new Path(); private final RectF b = new RectF(); private final Context c; private Canvas v;
        Pen(Context c) { this.c = c; }
        void on(Canvas v, float k) { this.v = v; v.save(); v.scale(k, k); } void off() { v.restore(); v = null; }
        @Override public void path(float[] a, int n, float w, int col) { q.rewind(); q.moveTo(a[0], a[1]); for (int i = 1; i < n; i++) q.lineTo(a[2 * i], a[2 * i + 1]); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(w); p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeJoin(Paint.Join.ROUND); p.setColor(col); v.drawPath(q, p); }
        @Override public void circle(float x, float y, float r, int col) { p.setStyle(Paint.Style.FILL); p.setColor(col); v.drawCircle(x, y, r, p); }
        @Override public void rect(float l, float t, float r, float e, float rad, int col) { p.setStyle(Paint.Style.FILL); p.setColor(col); if (rad <= 0) v.drawRect(l, t, r, e, p); else { b.set(l, t, r, e); v.drawRoundRect(b, rad, rad, p); } }
        private void face(float size, int weight) { p.setTypeface(HealthViews.font(c, weight)); p.setTextSize(size); }
        @Override public void text(String s, float x, float y, float size, int weight, int col, int al) { face(size, weight); p.setStyle(Paint.Style.FILL); p.setColor(col); p.setTextAlign(al < 0 ? Paint.Align.LEFT : al == 0 ? Paint.Align.CENTER : Paint.Align.RIGHT); v.drawText(s, x, y, p); }
        @Override public float width(String s, float size, int weight) { face(size, weight); return p.measureText(s); }
    }
}
