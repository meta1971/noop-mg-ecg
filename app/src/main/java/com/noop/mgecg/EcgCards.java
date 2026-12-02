package com.noop.mgecg;

// FILE VERSION 0.108.0 (2 Dec 2026): a card that fails to build leaves a short "Could not draw" line in its place instead of vanishing (add). Nothing else changed.
// FILE VERSION 0.101.0 (29 Nov 2026): NEW. Three cards under the ECG trends: YOUR USUAL BEAT (the newest averaged beat over the median of your earlier ones, on ECG paper), YOUR QT-RR LINE (every reading's QT against heart rate with the
// Bazett and Fridericia curves and your own fitted line) and CHECKED AGAINST THE H10 (how well the strap's beat times match a Polar H10 worn at the same time, from the readings that have an H10 file; tap to work out more).
// Drawing code never throws into the screen: a failure leaves the box empty. The numbers come from OwnBeat, PersonalQt and H10Validation, which are tested off the phone.

import android.app.Activity;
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
import java.util.Locale;

final class EcgCards {
    private EcgCards() {}
    private static final int INK = HealthViews.INK, MUT = HealthViews.MUT, GOLD = HealthViews.GOLD, TEAL = HealthViews.TEAL, ROSE = HealthViews.ROSE, BLUE = HealthViews.BLUE, GREEN = HealthViews.GREEN;

    /** Adds the three cards to box (call on the main thread). pts = TrendSeries.loadEcg result, oldest first. */
    static void add(final Activity a, LinearLayout box, List<TrendSeries.EcgPoint> pts) {
        try { box.addView(beatCard(a, pts), HeartGraph.lp(a, -1, -2, 10)); } catch (Throwable e) { failed(a, box, "YOUR USUAL BEAT"); }
        try { box.addView(qtCard(a, pts), HeartGraph.lp(a, -1, -2, 10)); } catch (Throwable e) { failed(a, box, "YOUR QT\u2013RR LINE"); }
        try { box.addView(h10Card(a), HeartGraph.lp(a, -1, -2, 10)); } catch (Throwable e) { failed(a, box, "CHECKED AGAINST THE H10"); }
    }

    /** 0.108.0: the place of a card that could not be built. */
    private static void failed(Context c, LinearLayout box, String name) {
        try { LinearLayout l = card(c); l.addView(title(c, name, null)); l.addView(note(c, "Could not draw this card."), HeartGraph.lp(c, -1, -2, 6)); box.addView(l, HeartGraph.lp(c, -1, -2, 10)); } catch (Throwable ignored) { }
    }

    private static LinearLayout card(Context c) {
        LinearLayout l = new LinearLayout(c); l.setOrientation(LinearLayout.VERTICAL); l.setBackground(HealthViews.glass(c, 20));
        int p = Math.round(HealthViews.dp(c, 16)); l.setPadding(p, Math.round(HealthViews.dp(c, 14)), p, Math.round(HealthViews.dp(c, 14))); return l;
    }

    private static TextView title(Context c, String s, String pillText) {
        TextView t = HeartGraph.label(c, s, 11, MUT, 400); return t;
    }

    private static TextView note(Context c, String s) { TextView t = HeartGraph.label(c, s, 12.5f, MUT, 400); t.setLineSpacing(0, 1.25f); return t; }

    // ------------------------------------------------------------------ YOUR USUAL BEAT
    private static View beatCard(Activity a, List<TrendSeries.EcgPoint> pts) {
        LinearLayout c = card(a); c.addView(title(a, "YOUR USUAL BEAT", null));
        List<double[]> beats = new ArrayList<double[]>(); int have = 0;
        double now = ScaleSetting.uv();
        for (TrendSeries.EcgPoint p : pts) {
            if (!p.good() || p.beatTag == null) continue; OwnBeat.Beat b = OwnBeat.parse(p.beatTag); if (b == null) continue;
            double f = Double.isNaN(p.uvThen) || p.uvThen <= 0 ? 1.0 : now / p.uvThen; double[] g = OwnBeat.toGrid(b, f); if (g != null) { beats.add(g); have++; }
        }
        double[][] un = OwnBeat.usualAndNewest(beats);
        if (un == null) {
            TextView t = note(a, "Your usual beat needs " + (OwnBeat.MIN_BASE + 1) + " good readings made with this version or later (you have " + have + "). Health > Data and tools > Rebuild saved readings adds the beat to your earlier readings from their raw files.");
            c.addView(t, HeartGraph.lp(a, -1, -2, 8)); return c;
        }
        int nb = Math.min(OwnBeat.MAX_BASE, beats.size() - 1);
        BeatView v = new BeatView(a); v.set(un[0], un[1], new ArrayList<double[]>(beats.subList(beats.size() - 1 - nb, beats.size() - 1)));
        c.addView(v, HeartGraph.lp(a, -1, Math.round(HealthViews.dp(a, 190)), 8));
        c.addView(legend(a, new int[] { GOLD, TEAL, HealthViews.alpha(TEAL, 0.25f) }, new String[] { "newest beat", "your usual (median of " + nb + ")", "middle half of your usual" }), HeartGraph.lp(a, -1, -2, 6));
        c.addView(note(a, OwnBeat.say(OwnBeat.compare(un[1], un[0], nb))), HeartGraph.lp(a, -1, -2, 8));
        return c;
    }

    private static View legend(Context c, int[] cols, String[] names) {
        android.text.SpannableStringBuilder sb = new android.text.SpannableStringBuilder();
        for (int i = 0; i < cols.length; i++) { int st = sb.length(); sb.append("■ "); sb.setSpan(new android.text.style.ForegroundColorSpan(cols[i]), st, sb.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE); sb.append(names[i]).append(i + 1 < cols.length ? "     " : ""); }
        TextView t = HeartGraph.label(c, "", 11.5f, MUT, 400); t.setText(sb); return t;
    }

    static final class BeatView extends View {
        private double[] usual, newest; private List<double[]> base = new ArrayList<double[]>();
        BeatView(Context c) { super(c); }
        void set(double[] u, double[] n, List<double[]> b) { usual = u; newest = n; base = b; invalidate(); }
        @Override protected void onDraw(Canvas cv) {
            try { paintIt(cv); } catch (Throwable ignored) { }
        }
        private void paintIt(Canvas cv) {
            if (usual == null || newest == null) return; Context c = getContext(); float w = getWidth(), h = getHeight(), padL = HealthViews.dp(c, 30), padB = HealthViews.dp(c, 18), padT = HealthViews.dp(c, 6), pw = w - padL - HealthViews.dp(c, 4), ph = h - padB - padT;
            double mn = 1e18, mx = -1e18; double[][] all = { usual, newest };
            for (double[] a : all) for (double v : a) if (!Double.isNaN(v)) { mn = Math.min(mn, v); mx = Math.max(mx, v); }
            double span = Math.max(mx - mn, 300), vstep = span > 2500 ? 500 : span > 1200 ? 200 : 100; mn = Math.floor((mn - 0.08 * span) / vstep) * vstep; mx = Math.ceil((mx + 0.08 * span) / vstep) * vstep;
            Paint g = HealthViews.paint(0x14FFFFFF); g.setStrokeWidth(1f); Paint tx = HealthViews.paint(MUT); tx.setTextSize(HealthViews.dp(c, 9.5f)); tx.setTypeface(HealthViews.font(c, 400));
            for (int ms = -280; ms <= 600; ms += 40) { float x = padL + (float) ((ms - OwnBeat.G0) / (OwnBeat.G1 - OwnBeat.G0) * pw); boolean big = ms % 200 == 0; g.setColor(big ? 0x26FFFFFF : 0x0DFFFFFF); cv.drawLine(x, padT, x, padT + ph, g); if (big) { tx.setTextAlign(Paint.Align.CENTER); cv.drawText(String.valueOf(ms), x, h - HealthViews.dp(c, 4), tx); } }
            for (double v = Math.ceil(mn / vstep) * vstep; v <= mx + 1e-9; v += vstep) { float y = (float) (padT + ph * (1 - (v - mn) / (mx - mn))); boolean big = Math.abs(v / (vstep * 5) - Math.rint(v / (vstep * 5))) < 1e-9; g.setColor(Math.abs(v) < 1e-9 ? 0x44FFFFFF : big ? 0x26FFFFFF : 0x0DFFFFFF); cv.drawLine(padL, y, w - HealthViews.dp(c, 4), y, g); if (big || Math.abs(v) < 1e-9) { tx.setTextAlign(Paint.Align.RIGHT); cv.drawText(String.valueOf((int) v), padL - HealthViews.dp(c, 3), y + HealthViews.dp(c, 3), tx); } }
            // the middle half of your earlier beats
            if (base != null && base.size() >= 4) {
                Path band = new Path(); float[] xs = new float[OwnBeat.GN], lo = new float[OwnBeat.GN], hi = new float[OwnBeat.GN]; boolean ok = true;
                for (int i = 0; i < OwnBeat.GN; i++) {
                    double[] col = new double[base.size()]; int k = 0; for (double[] b : base) if (!Double.isNaN(b[i])) col[k++] = b[i]; if (k < 4) { ok = false; break; }
                    double[] u = java.util.Arrays.copyOf(col, k); java.util.Arrays.sort(u); double q1 = u[(int) Math.floor(0.25 * (k - 1))], q3 = u[(int) Math.ceil(0.75 * (k - 1))];
                    xs[i] = padL + (float) (pw * i / (OwnBeat.GN - 1)); hi[i] = (float) (padT + ph * (1 - (q3 - mn) / (mx - mn))); lo[i] = (float) (padT + ph * (1 - (q1 - mn) / (mx - mn)));
                }
                if (ok) { band.moveTo(xs[0], hi[0]); for (int i = 1; i < OwnBeat.GN; i++) band.lineTo(xs[i], hi[i]); for (int i = OwnBeat.GN - 1; i >= 0; i--) band.lineTo(xs[i], lo[i]); band.close(); Paint f = HealthViews.paint(HealthViews.alpha(TEAL, 0.22f)); f.setStyle(Paint.Style.FILL); cv.drawPath(band, f); }
            }
            curve(cv, usual, mn, mx, padL, padT, pw, ph, TEAL, HealthViews.dp(c, 2.2f));
            curve(cv, newest, mn, mx, padL, padT, pw, ph, GOLD, HealthViews.dp(c, 2.0f));
        }
        private void curve(Canvas cv, double[] a, double mn, double mx, float padL, float padT, float pw, float ph, int col, float sw) {
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(sw); p.setColor(col); p.setStrokeJoin(Paint.Join.ROUND); Path path = new Path(); boolean pen = false;
            for (int i = 0; i < a.length; i++) { if (Double.isNaN(a[i])) { pen = false; continue; } float x = padL + (float) (pw * i / (a.length - 1)), y = (float) (padT + ph * (1 - (a[i] - mn) / (mx - mn))); if (!pen) { path.moveTo(x, y); pen = true; } else path.lineTo(x, y); }
            cv.drawPath(path, p);
        }
    }

    // ------------------------------------------------------------------ YOUR QT-RR LINE
    private static View qtCard(Activity a, List<TrendSeries.EcgPoint> pts) {
        LinearLayout c = card(a); c.addView(title(a, "YOUR QT–RR LINE", null));
        List<double[]> xy = new ArrayList<double[]>();      // {rr ms, qt ms, ts}
        for (TrendSeries.EcgPoint p : pts) {
            if (!p.good()) continue; double rr = p.rrMs, qt = p.qtMs;
            if (Double.isNaN(qt) || Double.isNaN(rr)) { double hr = p.hr, qcf = p.QTcF; if (Double.isNaN(hr) || hr <= 0 || Double.isNaN(qcf) || qcf <= 0) continue; rr = 60000.0 / hr; qt = qcf * Math.pow(rr / 1000.0, 1.0 / 3.0); }      // older readings: QT back from the Fridericia figure and the heart rate
            xy.add(new double[] { rr, qt, p.ts });
        }
        double[] q = new double[xy.size()], r = new double[xy.size()]; for (int i = 0; i < q.length; i++) { r[i] = xy.get(i)[0]; q[i] = xy.get(i)[1]; }
        PersonalQt.Fit fit = PersonalQt.fit(q, r);
        if (xy.size() < 3) { c.addView(note(a, "Needs readings with a QT. You have " + xy.size() + " so far."), HeartGraph.lp(a, -1, -2, 8)); return c; }
        QtView v = new QtView(a); v.set(xy, fit);
        c.addView(v, HeartGraph.lp(a, -1, Math.round(HealthViews.dp(a, 190)), 8));
        c.addView(legend(a, new int[] { GOLD, ROSE, BLUE, TEAL }, new String[] { "your readings", "Bazett", "Fridericia", fit.enough ? "your line" : "your line (provisional)" }), HeartGraph.lp(a, -1, -2, 6));
        c.addView(note(a, PersonalQt.say(fit)), HeartGraph.lp(a, -1, -2, 8));
        return c;
    }

    static final class QtView extends View {
        private List<double[]> xy = new ArrayList<double[]>(); private PersonalQt.Fit fit;
        QtView(Context c) { super(c); }
        void set(List<double[]> p, PersonalQt.Fit f) { xy = p; fit = f; invalidate(); }
        @Override protected void onDraw(Canvas cv) { try { paintIt(cv); } catch (Throwable ignored) { } }
        private void paintIt(Canvas cv) {
            if (xy.isEmpty()) return; Context c = getContext(); float w = getWidth(), h = getHeight(), padL = HealthViews.dp(c, 34), padB = HealthViews.dp(c, 20), padT = HealthViews.dp(c, 8), pw = w - padL - HealthViews.dp(c, 8), ph = h - padB - padT;
            double hrLo = 1e9, hrHi = -1e9, qLo = 1e9, qHi = -1e9; for (double[] p : xy) { double hr = 60000.0 / p[0]; hrLo = Math.min(hrLo, hr); hrHi = Math.max(hrHi, hr); qLo = Math.min(qLo, p[1]); qHi = Math.max(qHi, p[1]); }
            hrLo = Math.floor((hrLo - 6) / 5) * 5; hrHi = Math.ceil((hrHi + 6) / 5) * 5; if (hrHi - hrLo < 30) { double m = (hrHi + hrLo) / 2; hrLo = Math.floor((m - 15) / 5) * 5; hrHi = hrLo + 30; }
            double[] cb = new double[xy.size()], cf = new double[xy.size()]; for (int i = 0; i < cb.length; i++) { double rs = xy.get(i)[0] / 1000.0; cb[i] = xy.get(i)[1] / Math.pow(rs, 0.5); cf[i] = xy.get(i)[1] / Math.pow(rs, 1.0 / 3.0); }
            double kb = med(cb), kf = med(cf);
            double rrLo = 60000.0 / hrHi, rrHi = 60000.0 / hrLo; double[] ends = { kb * Math.pow(rrLo / 1000.0, 0.5), kb * Math.pow(rrHi / 1000.0, 0.5), kf * Math.pow(rrLo / 1000.0, 1 / 3.0), kf * Math.pow(rrHi / 1000.0, 1 / 3.0) };
            for (double e : ends) { qLo = Math.min(qLo, e); qHi = Math.max(qHi, e); }
            qLo = Math.floor((qLo - 10) / 10) * 10; qHi = Math.ceil((qHi + 10) / 10) * 10; if (qHi - qLo < 60) qHi = qLo + 60;
            Paint g = HealthViews.paint(0x14FFFFFF); g.setStrokeWidth(1f); Paint tx = HealthViews.paint(MUT); tx.setTextSize(HealthViews.dp(c, 9.5f)); tx.setTypeface(HealthViews.font(c, 400));
            for (double hr = hrLo; hr <= hrHi + 1e-9; hr += 5) { float x = padL + (float) ((hr - hrLo) / (hrHi - hrLo) * pw); boolean big = Math.abs(hr / 10 - Math.rint(hr / 10)) < 1e-9; g.setColor(big ? 0x26FFFFFF : 0x0DFFFFFF); cv.drawLine(x, padT, x, padT + ph, g); if (big) { tx.setTextAlign(Paint.Align.CENTER); cv.drawText(String.valueOf((int) hr), x, h - HealthViews.dp(c, 5), tx); } }
            double qs = (qHi - qLo) > 120 ? 40 : (qHi - qLo) > 60 ? 20 : 10;
            for (double qv = Math.ceil(qLo / qs) * qs; qv <= qHi + 1e-9; qv += qs) { float y = (float) (padT + ph * (1 - (qv - qLo) / (qHi - qLo))); g.setColor(0x1AFFFFFF); cv.drawLine(padL, y, padL + pw, y, g); tx.setTextAlign(Paint.Align.RIGHT); cv.drawText(String.valueOf((int) qv), padL - HealthViews.dp(c, 3), y + HealthViews.dp(c, 3), tx); }
            tx.setTextAlign(Paint.Align.LEFT); cv.drawText("bpm", padL + pw - HealthViews.dp(c, 22), padT + ph - HealthViews.dp(c, 4), tx);
            curve(cv, hrLo, hrHi, qLo, qHi, padL, padT, pw, ph, ROSE, 0.5, kb, 0, HealthViews.dp(c, 1.5f));
            curve(cv, hrLo, hrHi, qLo, qHi, padL, padT, pw, ph, BLUE, 1.0 / 3.0, kf, 0, HealthViews.dp(c, 1.5f));
            if (fit != null && !Double.isNaN(fit.b)) curve(cv, hrLo, hrHi, qLo, qHi, padL, padT, pw, ph, TEAL, fit.b, fit.qtAt1s, fit.enough ? 0 : 1, HealthViews.dp(c, 2.4f));
            double newest = -1; for (double[] p : xy) newest = Math.max(newest, p[2]);
            Paint d = new Paint(Paint.ANTI_ALIAS_FLAG); d.setStyle(Paint.Style.FILL);
            for (double[] p : xy) { float x = padL + (float) ((60000.0 / p[0] - hrLo) / (hrHi - hrLo) * pw), y = (float) (padT + ph * (1 - (p[1] - qLo) / (qHi - qLo))); d.setColor(HealthViews.alpha(GOLD, 0.8f)); cv.drawCircle(x, y, HealthViews.dp(c, p[2] == newest ? 5f : 3.2f), d); if (p[2] == newest) { Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG); ring.setStyle(Paint.Style.STROKE); ring.setColor(INK); ring.setStrokeWidth(HealthViews.dp(c, 1.4f)); cv.drawCircle(x, y, HealthViews.dp(c, 7.5f), ring); } }
        }
        private void curve(Canvas cv, double hrLo, double hrHi, double qLo, double qHi, float padL, float padT, float pw, float ph, int col, double expo, double k, int dashed, float sw) {
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(sw); p.setColor(col); if (dashed == 1) p.setPathEffect(new android.graphics.DashPathEffect(new float[] { HealthViews.dp(getContext(), 6), HealthViews.dp(getContext(), 4) }, 0));
            Path path = new Path(); boolean pen = false;
            for (int i = 0; i <= 60; i++) { double hr = hrLo + (hrHi - hrLo) * i / 60.0, qt = k * Math.pow(60.0 / hr, expo); float x = padL + (float) ((hr - hrLo) / (hrHi - hrLo) * pw), y = (float) (padT + ph * (1 - (qt - qLo) / (qHi - qLo))); if (y < padT - 2 || y > padT + ph + 2) { pen = false; continue; } if (!pen) { path.moveTo(x, y); pen = true; } else path.lineTo(x, y); }
            cv.drawPath(path, p);
        }
        private static double med(double[] a) { double[] u = a.clone(); java.util.Arrays.sort(u); return u.length % 2 == 1 ? u[u.length / 2] : (u[u.length / 2 - 1] + u[u.length / 2]) / 2.0; }
    }

    // ------------------------------------------------------------------ CHECKED AGAINST THE H10
    private static View h10Card(final Activity a) {
        final LinearLayout c = card(a); c.addView(title(a, "CHECKED AGAINST THE H10", null));
        final File dir = a.getExternalFilesDir(null);
        final LinearLayout body = new LinearLayout(a); body.setOrientation(LinearLayout.VERTICAL); c.addView(body, HeartGraph.lp(a, -1, -2, 6));
        final TextView status = note(a, "");
        final Handler ui = new Handler(Looper.getMainLooper());
        final Runnable[] refresh = new Runnable[1];
        refresh[0] = new Runnable() { @Override public void run() {
            body.removeAllViews();
            List<H10Validation.Row> rows = H10Validation.readCache(dir); H10Validation.Total t = H10Validation.total(rows);
            if (t.readings > 0) {
                LinearLayout tiles = new LinearLayout(a); tiles.setOrientation(LinearLayout.HORIZONTAL);
                tiles.addView(tile(a, String.format(Locale.UK, "%.1f%%", t.foundPct), "beats found", GREEN), new LinearLayout.LayoutParams(0, -2, 1f));
                tiles.addView(tile(a, String.format(Locale.UK, "%.1f%%", t.extraPct), "extra beats", t.extraPct > 3 ? GOLD : GREEN), new LinearLayout.LayoutParams(0, -2, 1f));
                tiles.addView(tile(a, Double.isNaN(t.rrSdMs) ? "–" : String.format(Locale.UK, "%.1f ms", t.rrSdMs), "gap error", BLUE), new LinearLayout.LayoutParams(0, -2, 1f));
                body.addView(tiles, HeartGraph.lp(a, -1, -2, 0));
            }
            body.addView(note(a, H10Validation.say(t)), HeartGraph.lp(a, -1, -2, 8));
        } };
        refresh[0].run();
        TextView go = HeartGraph.pill(a, "Check my readings that have an H10", HealthViews.alpha(BLUE, 0.16f), BLUE); go.setPadding(Math.round(HealthViews.dp(a, 14)), Math.round(HealthViews.dp(a, 8)), Math.round(HealthViews.dp(a, 14)), Math.round(HealthViews.dp(a, 8)));
        go.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) {
            if (busy) return; busy = true; status.setText("Working through your readings that have an H10 file, newest first. This takes a few seconds each; the card updates as it goes.");
            new Thread(new Runnable() { @Override public void run() {
                try {
                    List<H10Validation.Row> rows = H10Validation.readCache(dir); java.util.Set<Long> done = new java.util.HashSet<Long>(); for (H10Validation.Row r : rows) if (EcgReport.BUILD.equals(r.build)) done.add(r.unix);
                    File[] fs = dir.listFiles(); List<File> reps = new ArrayList<File>(); if (fs != null) for (File f : fs) { String n = f.getName(); if (n.startsWith("ecg_report_") && n.endsWith(".html") && H10Validation.hasH10(f, dir)) reps.add(f); }
                    java.util.Collections.sort(reps, new java.util.Comparator<File>() { @Override public int compare(File x, File y) { return y.getName().compareTo(x.getName()); } });
                    int todo = 0, n = 0; for (File f : reps) if (!done.contains(H10Validation.unixOf(f))) todo++;
                    for (File f : reps) {
                        long u = H10Validation.unixOf(f); if (done.contains(u)) continue; n++; final String msg = "Checking " + n + " of " + todo + "...";
                        ui.post(new Runnable() { @Override public void run() { status.setText(msg); } });
                        H10Validation.Row r = H10Validation.one(f, dir, EcgReport.BUILD);
                        List<H10Validation.Row> keep = new ArrayList<H10Validation.Row>(); for (H10Validation.Row o : H10Validation.readCache(dir)) if (o.unix != u) keep.add(o);
                        if (r == null) { r = new H10Validation.Row(); r.unix = u; r.build = EcgReport.BUILD; }      // nothing to compare: remembered so it is not tried again this build
                        keep.add(r); H10Validation.writeCache(dir, keep);
                        ui.post(refresh[0]);
                    }
                    final String fin = reps.isEmpty() ? "No reading has an H10 recording beside it (h10_ecg_*.csv)." : "Done: " + reps.size() + " readings have an H10 file.";
                    ui.post(new Runnable() { @Override public void run() { status.setText(fin); refresh[0].run(); } });
                } catch (Throwable t) { final String m = "Could not finish: " + t.getClass().getSimpleName(); ui.post(new Runnable() { @Override public void run() { status.setText(m); } }); }
                busy = false;
            } }, "h10-validation").start();
        } });
        c.addView(go, HeartGraph.lp(a, -2, -2, 10)); c.addView(status, HeartGraph.lp(a, -1, -2, 6));
        return c;
    }
    private static volatile boolean busy;

    private static View tile(Context c, String big, String small, int col) {
        LinearLayout t = new LinearLayout(c); t.setOrientation(LinearLayout.VERTICAL); t.setGravity(Gravity.CENTER_HORIZONTAL);
        t.addView(HeartGraph.label(c, big, 24, col, 300)); t.addView(HeartGraph.label(c, small, 11.5f, MUT, 400)); return t;
    }
}
