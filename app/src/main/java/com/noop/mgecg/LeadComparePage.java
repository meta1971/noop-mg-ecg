package com.noop.mgecg;

// FILE VERSION 0.151.0 (23 Dec 2026): (COMPARE) the page 'Compare runs' (copy A, from the Lead runs page): tap two or three finished runs, then the table and the averaged beats of leads I and III laid over
//   each other on one scale (LeadCompare has the rules). The files are read and the joins made on a worker thread. Reads only. NOT RUN ON A DEVICE.

import android.app.Dialog;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;

final class LeadComparePage {
    private LeadComparePage() { }

    static final int[] COL = { HealthViews.GOLD, HealthViews.BLUE, HealthViews.ROSE };
    static final int SHOWN = 20;

    static void open(NewLookActivity a) { try { if (CopyB.B || CopyB.H) return; new Screen(a).show(); } catch (Throwable e) { try { a.toast("Compare runs could not open; the rest works."); } catch (Throwable ignored) { } } }

    private static final class Screen {
        final NewLookActivity a; final Context app; final LinearLayout col; final Dialog d; final Handler h = new Handler(Looper.getMainLooper());
        List<LeadPacket> all = new ArrayList<>(); List<RunCheck.Rec> recs = new ArrayList<>(); List<LeadCompare.Col> runs = new ArrayList<>(); final List<String> picked = new ArrayList<>(); LinearLayout result; int gen, shown = SHOWN;

        Screen(NewLookActivity act) { a = act; app = a.getApplicationContext(); col = new LinearLayout(a); d = RunUi.screen(a, "Two or three finished runs", "Compare runs", col); }
        private boolean gone() { return !d.isShowing() || a.isFinishing() || a.isDestroyed(); }

        void show() {
            col.addView(RunUi.t(a, "Reading the stored runs…", 13, RunUi.MUT, 400), RunUi.lp(a, -1, -2, 16)); d.show();
            new Thread(new Runnable() { @Override public void run() {
                List<LeadPacket> l = null; List<RunCheck.Rec> r = new ArrayList<>(); List<LeadCompare.Col> c = new ArrayList<>();
                try {
                    l = LeadStore.all(LeadLink.dir(app)); r = RunCheckLog.all(app); c = LeadCompare.list(l, r, TimeZone.getDefault()); File ext = app.getExternalFilesDir(null);
                    for (int i = 0; i < c.size() && i < SHOWN; i++) if (c.get(i).rec == null) own(c.get(i), ext);
                } catch (Throwable ignored) { }
                final List<LeadPacket> l1 = l; final List<RunCheck.Rec> r1 = r; final List<LeadCompare.Col> c1 = c;
                h.post(new Runnable() { @Override public void run() { if (gone()) return; if (l1 != null) all = l1; recs = r1; runs = c1; build(l1 == null); } });
            } }, "lead-compare").start();
        }

        /** A run from before 0.151.0: this copy's own strap vector from its reading's notes (posture_g), so the wrist can still be compared. */
        private static void own(LeadCompare.Col c, File ext) {
            for (LeadPacket p : c.ps) if ("A".equals(p.letter)) {
                Map<String, String> n = ReadingNotes.forReading(ext, p.startMs / 1000L); String g = n == null ? null : n.get("posture_g"); double[] v = g == null ? null : PostureCheck.parse(g.replace(';', ','));
                if (v == null) return;
                RunCheck.Rec r = new RunCheck.Rec(); r.run = c.run; r.triAt = c.atMs; r.g.put("A", v); String h = n.get("lead_h10_recording"); r.h10 = "yes".equals(h) ? 1 : "no".equals(h) ? 0 : -1; c.rec = r; return;
            }
        }

        private void build(boolean failed) {
            col.removeAllViews();
            if (runs.isEmpty()) { col.addView(RunUi.t(a, failed ? "The stored runs could not be read." : "No finished run with two straps is kept in this copy yet.", 14, RunUi.INK, 400), RunUi.lp(a, -1, -2, 16)); return; }
            result = new LinearLayout(a); result.setOrientation(LinearLayout.VERTICAL); col.addView(result, RunUi.lp(a, -1, -2, 12));
            col.addView(RunUi.caps(a, "TAP TWO OR THREE RUNS", RunUi.TEAL), RunUi.lp(a, -1, -2, 16));
            for (int i = 0; i < runs.size() && i < shown; i++) {
                final LeadCompare.Col c = runs.get(i); final LinearLayout r = RunUi.hrow(a); r.setMinimumHeight(RunUi.dp(a, 52)); r.setPadding(RunUi.dp(a, 14), RunUi.dp(a, 8), RunUi.dp(a, 14), RunUi.dp(a, 8));
                final int at = picked.indexOf(c.key);
                r.setBackground(RunUi.round(a, at >= 0 ? HealthViews.alpha(COL[at], 0.12f) : 0x0DFFFFFF, 16, at >= 0 ? COL[at] : 0x1AFFFFFF));
                StringBuilder st = new StringBuilder(); for (LeadPacket p : c.ps) st.append(st.length() == 0 ? "" : ", ").append(p.letter);
                r.addView(RunUi.t(a, c.run + (c.tag.isEmpty() ? "" : "  ·  " + c.tag), 14.5f, RunUi.INK, 600), new LinearLayout.LayoutParams(0, -2, 1f)); r.addView(RunUi.t(a, c.when + "  ·  " + st, 12, RunUi.MUT, 400));
                r.setContentDescription("Run " + c.run + ", " + c.when + (at >= 0 ? ", picked" : ""));
                r.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) {
                    if (!picked.remove(c.key)) { if (picked.size() >= LeadCompare.MAX) { a.toast("Three at most. Tap one to take it off."); return; } picked.add(c.key); }
                    build(false); work();
                } });
                col.addView(r, RunUi.lp(a, -1, -2, 8));
            }
            if (runs.size() > shown) col.addView(RunUi.button(a, "Show more runs", false, new Runnable() { @Override public void run() { shown += SHOWN; build(false); work(); } }), RunUi.lp(a, -1, -2, 12));
            col.addView(RunUi.t(a, LeadCompare.NOTE, 11.5f, RunUi.MUT, 400), RunUi.lp(a, -1, -2, 14));
        }

        private void work() {
            final int g = ++gen; result.removeAllViews();
            if (picked.size() < 2) { if (picked.size() == 1) result.addView(RunUi.t(a, "Tap one more run.", 14, RunUi.GOLD, 600)); return; }
            result.addView(RunUi.t(a, "Working it out…", 13, RunUi.MUT, 400));
            final List<LeadCompare.Col> cs = new ArrayList<>(); for (String k : picked) for (LeadCompare.Col c : runs) if (c.key.equals(k)) cs.add(c);
            java.util.Collections.sort(cs, new java.util.Comparator<LeadCompare.Col>() { @Override public int compare(LeadCompare.Col x, LeadCompare.Col y) { return Long.compare(x.atMs, y.atMs); } });      // the oldest first: the turns are against it
            final List<LeadPacket> pk = all; final List<RunCheck.Rec> rc = recs;
            new Thread(new Runnable() { @Override public void run() {
                List<String[]> t = null; String b = "";
                try { for (LeadCompare.Col c : cs) LeadCompare.fill(c); t = LeadCompare.table(cs); b = LeadCompare.bandLine(cs, pk, rc); } catch (Throwable ignored) { }
                final List<String[]> t1 = t; final String b1 = b;
                h.post(new Runnable() { @Override public void run() { if (g != gen || gone()) return; try { draw(cs, t1, b1); } catch (Throwable ignored) { } } });
            } }, "lead-compare-join").start();
        }

        private int colour(LeadCompare.Col c) { int k = picked.indexOf(c.key); return k < 0 || k >= COL.length ? RunUi.INK : COL[k]; }

        private void draw(List<LeadCompare.Col> cs, List<String[]> t, String band) {
            result.removeAllViews();
            if (t == null) { result.addView(RunUi.t(a, "These runs could not be compared.", 14, RunUi.GOLD, 600)); return; }
            LinearLayout c = RunUi.glass(a, 20, 12);
            for (int i = 0; i < t.size(); i++) {
                String[] r = t.get(i); LinearLayout row = RunUi.hrow(a); row.setGravity(Gravity.TOP); row.setPadding(0, RunUi.dp(a, 6), 0, RunUi.dp(a, 6));
                row.addView(RunUi.t(a, r[0], 12, RunUi.MUT, 400), new LinearLayout.LayoutParams(0, -2, 1f));
                for (int k = 1; k < r.length; k++) { TextView v = RunUi.t(a, r[k], i == 0 ? 13 : 12.5f, i == 0 ? colour(cs.get(k - 1)) : RunUi.INK, i == 0 ? 600 : 400); v.setPadding(RunUi.dp(a, 6), 0, 0, 0); row.addView(v, new LinearLayout.LayoutParams(0, -2, 1f)); }
                c.addView(row, new LinearLayout.LayoutParams(-1, -2));
            }
            result.addView(c, new LinearLayout.LayoutParams(-1, -2));
            if (!band.isEmpty()) result.addView(RunUi.t(a, band, 13, RunUi.INK, 500), RunUi.lp(a, -1, -2, 10));
            for (String lead : new String[] { "I", "III" }) {
                List<float[]> b = new ArrayList<>(); List<Integer> pre = new ArrayList<>(), co = new ArrayList<>();
                for (LeadCompare.Col x : cs) if (LeadCompare.joined(x) && x.r.leads.get(lead) != null) { b.add(x.r.leads.get(lead)); pre.add(x.r.pre); co.add(colour(x)); }
                if (b.size() < 2) continue;
                result.addView(RunUi.caps(a, "LEAD " + lead + ", AVERAGED BEATS", RunUi.MUT), RunUi.lp(a, -1, -2, 14)); result.addView(new Overlay(a, lead, b, pre, co), RunUi.lp(a, -1, RunUi.dp(a, 170), 6));
            }
            result.addView(RunUi.t(a, "Each picture: 300 ms before to 500 ms after the peak of lead I, one scale for all runs. The colours are those of the runs." + ScaleSetting.tag(), 11.5f, RunUi.MUT, 400), RunUi.lp(a, -1, -2, 6));
        }
    }

    /** The averaged beats of one lead of the picked runs, one scale. */
    private static final class Overlay extends View {
        private static final int BEFORE = 150, AFTER = 250; private final List<float[]> b; private final List<Integer> pre, co; private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); private final Path path = new Path(); private float lo, hi;
        Overlay(Context c, String lead, List<float[]> b, List<Integer> pre, List<Integer> co) {
            super(c); this.b = b; this.pre = pre; this.co = co; setContentDescription("Averaged beats of lead " + lead + " of " + b.size() + " runs, laid over each other");
            for (int k = 0; k < b.size(); k++) for (int i = Math.max(0, pre.get(k) - BEFORE); i < Math.min(b.get(k).length, pre.get(k) + AFTER); i++) { float v = b.get(k)[i]; if (Float.isNaN(v)) continue; lo = Math.min(lo, v); hi = Math.max(hi, v); }
            if (hi - lo < 50f) { hi += 25f; lo -= 25f; } float m = (hi - lo) * 0.08f; hi += m; lo -= m;
        }
        private float d(float v) { return HealthViews.dp(getContext(), v); }
        @Override protected void onDraw(Canvas cv) {
            float w = getWidth(), ht = getHeight(), x0 = d(8), x1 = w - d(8), pt = d(8), pb = ht - d(8), k1 = (x1 - x0) / (BEFORE + AFTER), ph = pb - pt;
            p.setPathEffect(null); p.setStyle(Paint.Style.FILL); p.setColor(0xFF0D1015); cv.drawRoundRect(0, 0, w, ht, d(12), d(12), p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1f, d(0.6f))); p.setColor(0x33FFFFFF); float z = pb - (0 - lo) / (hi - lo) * ph; cv.drawLine(x0, z, x1, z, p); p.setColor(0x1AFFFFFF); cv.drawLine(x0 + BEFORE * k1, pt, x0 + BEFORE * k1, pb, p);
            for (int k = 0; k < b.size(); k++) {
                float[] y = b.get(k); path.reset(); boolean pen = false;
                for (int i = -BEFORE; i < AFTER; i++) { int ix = pre.get(k) + i; if (ix < 0 || ix >= y.length || Float.isNaN(y[ix])) { pen = false; continue; } float X = x0 + (i + BEFORE) * k1, Y = pb - (y[ix] - lo) / (hi - lo) * ph; if (pen) path.lineTo(X, Y); else { path.moveTo(X, Y); pen = true; } }
                p.setStrokeWidth(d(1.7f)); p.setStrokeJoin(Paint.Join.ROUND); p.setColor(co.get(k)); cv.drawPath(path, p);
            }
            float bar = LeadText.barUv(hi - lo), bh = bar / (hi - lo) * ph, bx = x1 - d(4); p.setStrokeWidth(d(1.4f)); p.setColor(HealthViews.MUT); cv.drawLine(bx, pt, bx, pt + bh, p);
            p.setStyle(Paint.Style.FILL); p.setTextAlign(Paint.Align.RIGHT); p.setTextSize(d(10)); cv.drawText(bar >= 1000 ? Math.round(bar / 1000f) + " mV" : Math.round(bar) + " uV", bx - d(4), pt + d(9), p);
        }
    }
}
