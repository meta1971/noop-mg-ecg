package com.noop.mgecg;

// FILE VERSION 0.133.0 (12 Dec 2026): the page of the mix he picked (12 Dec 12:44): Views holds the six tiles with their strips, the state line, the 5-minute graph, the Live | Calm switch and the Calm
//   views; the controller notes a snapshot every 5 s (LiveHist), refills the history when the page opens, sets every number once a second, lights a band when a tile is tapped and runs the pacer
//   only while the Calm tab is on screen. The ring no longer carries words (LiveHrRing.setModel(model)). The faster sync and everything it does are unchanged.
// FILE VERSION 0.132.0 (12 Dec 2026): NEW. The live heart-rate screen's moving part (the page itself is built by HealthActivity.liveView, his pick 12 Dec 10:28 = screen 4
//   of A778). While the page is on screen (attached and its window visible) a 100 ms loop: takes every new live frame from LiveHr.latest() into LiveCalc, swells the
//   ball once per beat (at the current beat interval, re-timed on each frame that carries beat times), rebuilds the ring once a second, keeps the faster sync on
//   (MainActivity.liveTailKeep every 2 s; his word 12 Dec 10:28 "sync every few seconds whilst it's live") and every 3 s reads taps, the wrist state, the battery
//   level and today's first step count from the day database on its own thread. Off screen nothing runs and the faster sync lapses within about 10 s.

import android.content.Context;
import android.database.Cursor;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static com.noop.mgecg.HealthViews.*;

final class LiveScreen {
    private LiveScreen() {}

    /** The page root: a ScrollView whose controller runs only while it is attached to a visible window. */
    static final class Root extends ScrollView {
        final Controller ctl;
        Root(Context c, Controller ctl) { super(c); this.ctl = ctl; setFillViewport(true); setVerticalScrollBarEnabled(false); }
        @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); ctl.visible(getWindowVisibility() == VISIBLE); }
        @Override protected void onDetachedFromWindow() { ctl.visible(false); super.onDetachedFromWindow(); }
        @Override protected void onWindowVisibilityChanged(int vis) { super.onWindowVisibilityChanged(vis); ctl.visible(vis == VISIBLE && getWindowToken() != null); }
    }

    static final int MODE_LIVE = 0, MODE_CALM = 1;
    interface ModeListener { void changed(int mode); }

    /** The views the controller fills (made by LiveUi.addBody and HealthActivity.liveView). */
    static final class Views {
        LiveHrRing ring; TextView liveDot, liveLine, wristChip, battChip, state, strapAge;
        final TextView[] strapVal = new TextView[3];
        // the six tiles, in band order (HEART RATE, RHYTHM, BREATHING, HRV, SIGNAL, MOVEMENT)
        final LinearLayout[] tile = new LinearLayout[6]; final android.graphics.drawable.GradientDrawable[] tileBg = new android.graphics.drawable.GradientDrawable[6];
        final TextView[] tileVal = new TextView[6], tileUnit = new TextView[6], tileDelta = new TextView[6]; final LiveCharts.Strip[] strip = new LiveCharts.Strip[6];
        LiveCharts.Graph hrGraph, hrvGraph;
        // the Live | Calm switch and the Calm tab
        LinearLayout liveBox, calmBox; TextView segLive, segCalm; LiveCharts.Pacer pacer; TextView calmRate;
        final TextView[] calmVal = new TextView[3], calmUnit = new TextView[3], calmDelta = new TextView[3];
        int mode = MODE_LIVE, lit = -1; ModeListener modeListener;

        /** Shows the Live or the Calm tab (and tells the controller). */
        void showMode(int m) {
            if (liveBox == null || calmBox == null || m == mode) return;      // a second tap on the tab already shown starts nothing again
            mode = m;
            liveBox.setVisibility(m == MODE_LIVE ? View.VISIBLE : View.GONE); calmBox.setVisibility(m == MODE_CALM ? View.VISIBLE : View.GONE);
            LiveUi.segStyle(segLive, m == MODE_LIVE); LiveUi.segStyle(segCalm, m == MODE_CALM);
            if (modeListener != null) modeListener.changed(m);
        }

        /** A tile was tapped: light its band on the ring, or all bands again when it was the lit one. */
        void light(int k) {
            lit = lit == k ? -1 : k;
            if (ring != null) ring.setLit(lit);
            for (int i = 0; i < 6; i++) if (tileBg[i] != null) tileBg[i].setStroke(Math.max(1, Math.round(HealthViews.dp(tile[i].getContext(), i == lit ? 1.6f : 1f))), i == lit ? LiveUi.LANE_COL[i] : 0x0FFFFFFF);
        }
    }

    private static final ExecutorService EXEC = Executors.newSingleThreadExecutor();

    static final class Controller {
        private final Context app; private final Views v; private final LiveCalc.Zone zone;
        private final Handler h = new Handler(Looper.getMainLooper());
        private boolean on, prefilled;
        private long lastSeq, lastSeenMs, lastPulse, nextPulse, lastBuild, lastSlow, lastKeep;
        private int rrNow;
        private volatile long[] taps = new long[0];
        private volatile boolean offWrist; private volatile long wristMs;
        private volatile int battPct = -1;
        private volatile int stepsBase = -1; private volatile long stepsDayStart = -1L;
        private long calmFrom; private double calmBase = Double.NaN; private LiveCalc.Out lastOut;

        Controller(Context c, Views v, final int maxHr) {
            this.app = c.getApplicationContext(); this.v = v;
            this.zone = new LiveCalc.Zone() { @Override public int of(int hr) { return HealthModel.zoneOfHr(hr, maxHr); } };
            v.modeListener = new ModeListener() { @Override public void changed(int m) { onMode(m); } };
        }

        /** The Live | Calm switch was tapped: Calm starts a session (its start time and the HRV then) and the pacer; Live stops the pacer. */
        private void onMode(int m) {
            long now = System.currentTimeMillis();
            if (m == MODE_CALM) {
                calmFrom = now; calmBase = lastOut == null || !lastOut.live ? Double.NaN : lastOut.rmssd;
                if (v.pacer != null) v.pacer.run(on, calmFrom);
                if (on && lastOut != null) { try { showNew(lastOut, now); } catch (Throwable ignored) { } }      // not build(): a second build in the same second would step the breathing tracker twice
            } else if (v.pacer != null) v.pacer.run(false, 0L);
        }

        void visible(boolean vis) {
            if (vis == on) return;
            on = vis; h.removeCallbacks(tick);
            if (!on && v.pacer != null) v.pacer.run(false, 0L);
            if (on) {
                if (v.pacer != null && v.mode == MODE_CALM) v.pacer.run(true, calmFrom);
                LiveCalc.resetBreath();
                List<LiveHr.Sample> held = LiveHr.since(0L);      // every frame LiveHr kept in memory (about 8 min) since the app started
                LiveCalc.prefill(frames(held));
                LiveHist.backfill(System.currentTimeMillis());      // 0.133.0: the 5-minute strips and graph start full
                if (!held.isEmpty()) { LiveHr.Sample nw = held.get(held.size() - 1); lastSeq = Math.max(lastSeq, nw.seq); lastSeenMs = Math.max(lastSeenMs, nw.ms); }      // r2 review: not fed twice
                if (!prefilled) { prefilled = true; prefill(); }      // and the stored ones (after an app restart), merged by time
                lastBuild = 0L; h.post(tick);
            }
        }

        private final Runnable tick = new Runnable() { @Override public void run() {
            if (!on) return;
            try { step(System.currentTimeMillis()); } catch (Throwable ignored) { }
            h.postDelayed(this, 100L);
        } };

        private void step(long now) {
            for (LiveHr.Sample s : LiveHr.since(lastSeq)) {      // every frame since the last look, bursts included (review)
                lastSeq = s.seq; lastSeenMs = s.ms;
                LiveCalc.add(s.ms, s.hr, rrOf(s));
            }
            boolean live = lastSeenMs > 0L && now - lastSeenMs <= LiveCalc.LIVE_GAP_MS;
            if (live && rrNow > 0 && now >= nextPulse && v.ring != null) {
                v.ring.pulse(rrNow); lastPulse = now; nextPulse = LiveCalc.nextPulse(lastPulse, now, rrNow);
            }
            if (now - lastBuild >= 1000L) { lastBuild = now; build(now); }
            if (now - lastKeep >= 2000L) { lastKeep = now; try { MainActivity.liveTailKeep(); } catch (Throwable ignored) { } }
            if (now - lastSlow >= 3000L) { lastSlow = now; slow(now); }
        }

        /** type-40 frames carry intervals in ms; the standard 0x2A37 words (unit not settled) are not used here. */
        private static int[] rrOf(LiveHr.Sample s) { return (s.flags & 0x100) != 0 && s.rr != null ? s.rr : new int[0]; }
        private static List<LiveCalc.Frame> frames(List<LiveHr.Sample> l) {
            List<LiveCalc.Frame> out = new ArrayList<>();
            for (LiveHr.Sample s : l) out.add(new LiveCalc.Frame(s.ms, s.hr, rrOf(s)));
            return out;
        }

        private void build(long now) {
            List<LiveCalc.Frame> fr = LiveCalc.frames(now - 75000L, now);
            List<LiveSecs.Sec> secs = LiveSecs.range(now / 1000L - 75L, now / 1000L + 5L);
            LiveCalc.Frame lf = fr.isEmpty() ? null : fr.get(fr.size() - 1);
            boolean off = offWrist && (lf == null || wristMs >= lf.ms - 5000L);
            LiveCalc.Out o = LiveCalc.build(now, fr, secs, taps, off, zone, TimeZone.getDefault());
            if (v.ring != null) v.ring.setModel(o.m);
            lastOut = o;
            try { showNew(o, now); } catch (Throwable ignored) { }
            rrNow = o.live ? o.rrNow : 0;
            if (rrNow > 0 && o.lastBeatMs > 0L && now - o.lastBeatMs < 5000L) {      // re-time the pulse on the newest rebuilt beat: the next one is a whole number of intervals on
                long nx = o.lastBeatMs + rrNow; while (nx < now) nx += rrNow;
                if (Math.abs(nx - nextPulse) > 150L) nextPulse = nx;
            }
            LiveSecs.Sec ns = LiveSecs.newest();
            long ageS = ns == null ? -1L : Math.max(0L, (now - ns.ts * 1000L) / 1000L);
            boolean fresh = ns != null && ageS < 120L;
            if (v.liveDot != null) v.liveDot.setTextColor(o.live ? GREEN : 0xFF6B7890);
            if (v.liveLine != null) v.liveLine.setText(o.live ? (fresh ? "Live  ·  strap data " + ageS + " s ago (faster sync)" : "Live from the strap  ·  every beat")
                    : off ? "No live beats  ·  strap off the wrist" : !DayLog.enabled(app) ? "No live beats  ·  the day logger is off (it turns the live heart rate on)"
                    : MainActivity.linkRunning() ? "No live beats  ·  waiting for the strap" : "No live beats  ·  strap link is off");
            if (v.wristChip != null) {
                v.wristChip.setText("●  " + (o.live ? "On wrist" : off ? "Off wrist " + LiveCalc.hm(wristMs, TimeZone.getDefault()) : "No live beats"));
                v.wristChip.setTextColor(o.live ? GREEN : 0xFF98A3B3);
            }
            if (v.battChip != null) v.battChip.setText((battPct >= 0 ? "Battery " + battPct + " %" : "Battery —") + (fresh && !Double.isNaN(ns.cellC) ? "  ·  temp " + LiveSecs.cellZoneWord(ns.cellC) : ""));
            String age = fresh ? ageS + " s ago" : ns == null ? "waiting" : ageText(ageS);
            String[] val = {
                    fresh && !Double.isNaN(ns.skinC) ? String.format(Locale.UK, "%.1f °C", ns.skinC) : "—",
                    fresh && !Double.isNaN(ns.tiltDeg()) ? Math.round(ns.tiltDeg()) + "°" : "—",
                    ns != null && stepsBase >= 0 && LiveCalc.stepsToday(ns.steps, stepsBase) >= 0 ? String.format(Locale.UK, "%,d", LiveCalc.stepsToday(ns.steps, stepsBase)) : "—" };
            for (int k = 0; k < 3; k++) if (v.strapVal[k] != null) v.strapVal[k].setText(val[k]);
            if (v.strapAge != null) v.strapAge.setText("Strap records: " + age);
        }

        /** 0.133.0: the six tiles and their strips, the state line, the 5-minute graph and (on the Calm tab) the Calm views. */
        private void showNew(LiveCalc.Out o, long now) {
            LiveHist.note(now, o);
            List<LiveCalc.Frame> fr5 = LiveCalc.frames(now - LiveHist.GRAPH_MS, now);
            List<LiveHist.Snap> hist = LiveHist.since(now - LiveHist.GRAPH_MS - 12000L);
            List<double[]> spans = LiveHist.moveSpans(LiveSecs.range(now / 1000L - 300L, now / 1000L + 5L), now);
            List<Double> ticks = LiveHist.earlyTicks(LiveCalc.frames(now - LiveHist.GRAPH_MS - 20000L, now), now);
            LiveHist.Tile[] t = LiveHist.tiles(o, hist, fr5, spans, ticks.size(), now);
            LiveHist.HrStats hs = LiveHist.hrStats(fr5);
            for (int k = 0; k < 6; k++) {
                if (v.tileVal[k] != null) v.tileVal[k].setText(t[k].value);
                if (v.tileUnit[k] != null) v.tileUnit[k].setText(t[k].unit);
                if (v.tileDelta[k] != null) { v.tileDelta[k].setText(t[k].delta); v.tileDelta[k].setVisibility(t[k].delta.length() == 0 ? View.INVISIBLE : View.VISIBLE); }      // invisible, not gone: the tile keeps its height
                LiveUi.fit(v.tileVal[k], v.tileUnit[k], 38f, 22f);
                if (v.tile[k] != null) v.tile[k].setContentDescription(t[k].name.toLowerCase(Locale.UK) + " " + t[k].value + " " + t[k].unit + (t[k].delta.length() > 0 ? ", " + t[k].delta : ""));
            }
            if (v.strip[0] != null) { if (o.live && hs.n > 0) v.strip[0].setRange(hs.min, hs.max, hs.avg, o.hr); else v.strip[0].setRange(0, 0, Double.NaN, Double.NaN); }
            if (v.strip[1] != null) v.strip[1].setTicks(ticks);
            if (v.strip[2] != null) v.strip[2].setLine(LiveHist.series(hist, now, LiveHist.F_BR));
            if (v.strip[3] != null) v.strip[3].setLine(LiveHist.series(hist, now, LiveHist.F_HRV));
            if (v.strip[4] != null) v.strip[4].setLine(LiveHist.series(hist, now, LiveHist.F_SIG));
            if (v.strip[5] != null) v.strip[5].setSpans(spans);
            if (v.state != null) { String sl = LiveHist.stateLine(o); v.state.setText(sl); v.state.setVisibility(sl.length() == 0 ? View.GONE : View.VISIBLE); }
            if (v.hrGraph != null) v.hrGraph.setData(LiveHist.hrLine(fr5, now), spans, ticks, 300.0, 6.0, hs.avg, "5 min ago",
                    hs.n > 0 ? "min " + hs.min + "   avg " + Math.round(hs.avg) + "   max " + hs.max : "", "Waiting for live beats");
            if (v.mode == MODE_CALM && v.calmBox != null) {
                List<LiveHist.Snap> cs = LiveHist.since(calmFrom);
                double base = LiveHist.baseline(cs, calmFrom, calmBase);
                String rate = o.live && !Double.isNaN(o.br) ? String.valueOf(Math.round(o.br)) : "\u2014";
                if (v.calmRate != null) v.calmRate.setText("Guide 6 /min  \u00b7  you " + rate + " /min");
                String[] cv = { o.live && !Double.isNaN(o.rmssd) ? String.valueOf(Math.round(o.rmssd)) : "\u2014", o.live && o.hr > 0 ? String.valueOf(o.hr) : "\u2014", rate };
                String[] cu = { "ms", "bpm", "/min" };
                String[] cd = { o.live && !Double.isNaN(o.rmssd) ? LiveHist.change(o.rmssd - base, "start") : "", o.live && o.hi > 0 ? o.lo + "\u2013" + o.hi : "", "guide 6" };
                for (int k = 0; k < 3; k++) {
                    if (v.calmVal[k] != null) v.calmVal[k].setText(cv[k]);
                    if (v.calmUnit[k] != null) v.calmUnit[k].setText("\u2014".equals(cv[k]) ? "" : cu[k]);
                    if (v.calmDelta[k] != null) { v.calmDelta[k].setText(cd[k]); v.calmDelta[k].setVisibility(cd[k].length() == 0 ? View.INVISIBLE : View.VISIBLE); }
                    LiveUi.fit(v.calmVal[k], v.calmUnit[k], 30f, 18f);
                }
                if (v.hrvGraph != null) v.hrvGraph.setData(LiveHist.hrvSince(cs, calmFrom, now), null, null, Math.max(120.0, (now - calmFrom) / 1000.0), 4.0, Double.NaN, now - calmFrom >= 120000L ? "start" : "", "", "HRV needs about a minute of beats");
            }
        }

        private static String ageText(long s) { return s < 0 ? "—" : s < 90 ? s + " s ago" : s < 5400 ? (s / 60) + " min ago" : (s / 3600) + " h ago"; }

        /** The live heart rate already stored (the last 6 minutes), so the ring is full when the page opens. */
        private void prefill() {
            final long from = System.currentTimeMillis() - LiveCalc.KEEP_MS;
            EXEC.execute(new Runnable() { @Override public void run() {
                try {
                    List<LiveCalc.Frame> l = new ArrayList<>();
                    Cursor q = DayLog.db(app).rawQuery("SELECT ms, hr, flags, rr FROM live_hr WHERE ms >= ? ORDER BY ms", new String[] { String.valueOf(from) });
                    try {
                        while (q.moveToNext()) {
                            int[] rr = new int[0];
                            if ((q.getInt(2) & 0x100) != 0) {
                                String t = q.getString(3);
                                if (t != null && t.length() > 0) { String[] p = t.split(","); rr = new int[p.length]; for (int k = 0; k < p.length; k++) { try { rr[k] = Integer.parseInt(p[k].trim()); } catch (NumberFormatException e) { rr[k] = 0; } } }
                            }
                            l.add(new LiveCalc.Frame(q.getLong(0), q.getInt(1), rr));
                        }
                    } finally { q.close(); }
                    LiveCalc.prefill(l);
                    LiveHist.backfill(System.currentTimeMillis());      // 0.133.0: the stored frames fill the 5-minute strips too
                } catch (Throwable ignored) { }
            } });
        }

        /** Taps, wrist state, battery level and today's first step count (day database, own thread). */
        private void slow(final long now) {
            EXEC.execute(new Runnable() { @Override public void run() {
                try {
                    List<String[]> t = StrapEvents.byIds(app, now / 1000L - 75L, 20, 14);
                    long[] ms = new long[t.size()]; for (int k = 0; k < ms.length; k++) ms[k] = Long.parseLong(t.get(k)[0]) * 1000L;
                    taps = ms;
                    List<String[]> wr = StrapEvents.byIds(app, now / 1000L - 86400L, 1, 9, 10);
                    if (!wr.isEmpty()) { offWrist = "10".equals(wr.get(0)[1]); wristMs = Long.parseLong(wr.get(0)[0]) * 1000L; } else offWrist = false;
                } catch (Throwable ignored) { }
                try {
                    Cursor q = DayLog.db(app).rawQuery("SELECT text FROM events WHERE kind = 'battery' ORDER BY ms DESC LIMIT 1", null);
                    try { if (q.moveToFirst()) battPct = Integer.parseInt(q.getString(0).trim()); } finally { q.close(); }
                } catch (Throwable ignored) { }
                try {
                    java.util.Calendar c = java.util.Calendar.getInstance(); c.setTimeInMillis(now);
                    c.set(java.util.Calendar.HOUR_OF_DAY, 0); c.set(java.util.Calendar.MINUTE, 0); c.set(java.util.Calendar.SECOND, 0); c.set(java.util.Calendar.MILLISECOND, 0);
                    long day0 = c.getTimeInMillis() / 1000L;
                    if (stepsDayStart != day0) { stepsBase = -1; stepsDayStart = day0; }
                    if (stepsBase < 0) {
                        Cursor q = DayLog.db(app).rawQuery("SELECT steps FROM r18 WHERE ts >= ? ORDER BY ts ASC LIMIT 1", new String[] { String.valueOf(day0) });
                        try { if (q.moveToFirst()) stepsBase = q.getInt(0); } finally { q.close(); }
                    }
                } catch (Throwable ignored) { }
            } });
        }
    }
}
