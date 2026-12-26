package com.noop.mgecg;

// FILE VERSION 0.154.0 (24 Dec 2026): (PADS) NEW. The screen of the gel-pad session (copy A): one card a step from LeadPads.STEPS, each run with its Start button (LeadPage.startFromProcedure, the same start as every
//   lead run), the picture, the 4-minute wait, the wire check's verdict after run 2, which straps arrived after run 3, and Done ticks. A run that finished ticks its own step. Progress lives in the preferences
//   'lead_pads'; nothing else is stored, no strap command is sent. NOT RUN ON A DEVICE.
// 0.155.0 CHEST3 (26 Dec 2026): three ways on one screen (LeadPads.MODES): One clip first, Own clip when its test fails, One strap at a time as before; the choice is kept under 'mode'. The test's verdict stands under run 1, the places kept and the missing ones under the recording, the missing places have their own button. 'See the 12 leads' opens Lead12Page.

import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;
import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class LeadPadsPage {
    private LeadPadsPage() { }
    // was: static final String PREFS = "lead_pads", K_DONE = "done_", K_WAIT = "wait_ms";      // 0.155.0 CHEST3 (was)
    static final String PREFS = "lead_pads", K_DONE = "done_", K_WAIT = "wait_ms", K_MODE = "mode", K_PLAN = "clip_plans";      // 0.155.0 CHEST3
    private static WeakReference<Dialog> showing = new WeakReference<>(null);
    // 0.155.0 CHEST3 begin
    static int mode(Context c) { int m = prefs(c).getInt(K_MODE, LeadPads.M_ONE); return m < 0 || m > 2 ? LeadPads.M_ONE : m; }
    static LeadPads.Step[] steps(Context c) { return LeadPads.steps(mode(c)); }
    /** The places of a guided recording as they were called, by its shared start; the newest 20 are kept. */
    static void keepPlan(Context c, long triAt, String[] plan) {
        try { java.util.TreeMap<Long, String[]> m = plans(c); m.put(triAt, plan); while (m.size() > 20) m.remove(m.firstKey()); StringBuilder b = new StringBuilder(); for (Map.Entry<Long, String[]> e : m.entrySet()) b.append(b.length() == 0 ? "" : ";").append(e.getKey()).append('=').append(LeadClip.join(e.getValue())); prefs(c).edit().putString(K_PLAN, b.toString()).apply(); } catch (Throwable ignored) { }
    }
    static java.util.TreeMap<Long, String[]> plans(Context c) {
        java.util.TreeMap<Long, String[]> m = new java.util.TreeMap<>(); try { for (String x : prefs(c).getString(K_PLAN, "").split(";")) { int k = x.indexOf('='); String[] p = k <= 0 ? null : LeadClip.split(x.substring(k + 1)); if (p != null) m.put(Long.parseLong(x.substring(0, k)), p); } } catch (Throwable ignored) { } return m;
    }
    private static volatile String test = "", clipHead = "", readKey = ""; private static volatile int testState = -1; private static volatile List<String> missing = new java.util.ArrayList<>(); private static volatile long clipMs; private static volatile boolean clipOwn, clipOk; static volatile boolean testBlind; private static volatile LeadRebuild.Left left; private static volatile String making = "";
    /** The test's verdict and what the newest guided recording kept, of the last six hours; worked out again only when packets came in. */
    private static void readClips(Context app, List<LeadPacket> all, long now) {
        long cut = Math.max(0L, -prefs(app).getLong(K_DONE + LeadPads.XT, 0L)), at = 0L, last = 0L; int n = 0; for (LeadPacket q : all) if (q != null && now - q.triAt < LeadPads.SESSION_MS) { if (LeadClip.TEST.equals(q.run) && q.triAt > cut) { at = Math.max(at, q.triAt); n++; } if (LeadClip.part(q.run)) { last = Math.max(last, q.triAt); n++; } }
        String key = at + "|" + last + "|" + n + "|" + cut; if (key.equals(readKey)) return;
        if (at == 0L) { test = ""; testState = -1; testBlind = false; } else { List<LeadPacket> ps = LeadStore.keyOf(all, LeadClip.TEST + "|" + at); LeadClip.Verdict v = LeadClip.verdict(ps, LeadClip.usual(all)); boolean wait = ps.size() < 3 && now - at < 120000L; test = wait ? "The test is being worked out\u2026" : v.text; testState = wait ? -1 : v.state; testBlind = !wait && v.blind.contains("A"); if (wait) key = ""; }
        if (last == 0L) { clipHead = ""; missing = new java.util.ArrayList<>(); clipMs = 0L; } else {
            Lead12.Result r = Lead12.clips(all, plans(app)); clipMs = last; clipOwn = r.own; clipOk = r.ok() && !r.failed; missing = Lead12.open(r); StringBuilder b = new StringBuilder(); for (String m : missing) b.append(b.length() == 0 ? "" : ", ").append(LeadClip.place(m));
            clipHead = !r.ok() || r.failed ? (r.notes.isEmpty() ? "Nothing could be worked out from this recording." : r.notes.get(0)) : b.length() == 0 ? "All places are there. See your 12 leads below." : "Missing: " + b + ". Record only those below, or go on.";
        }
        readKey = key;
    }
    // 0.155.0 CHEST3 end
    static volatile long wantedMs;      // a result card's way back: honoured within 15 s by LeadPage
    static SharedPreferences prefs(Context c) { return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE); }
    private static volatile Map<String, Long> ran = new HashMap<>(); private static volatile String wire = "", straps = ""; private static volatile boolean wireBad, strapsBad;

    /** A tick counts for six hours. */
    static boolean[] done(Context c) {
        // was: boolean[] d = new boolean[LeadPads.STEPS.length]; long now = System.currentTimeMillis(); SharedPreferences p = prefs(c); Map<String, Long> r = ran;      // 0.155.0 CHEST3 (was)
        LeadPads.Step[] st = steps(c); boolean[] d = new boolean[st.length]; long now = System.currentTimeMillis(); SharedPreferences p = prefs(c); Map<String, Long> r = ran;      // 0.155.0 CHEST3
        // was: for (int i = 0; i < d.length; i++) { String id = LeadPads.STEPS[i].id; d[i] = LeadPads.stepDone(p.getLong(K_DONE + id, 0L), r.get(id), now); }      // 0.155.0 CHEST3 (was)
        for (int i = 0; i < d.length; i++) { String id = st[i].id; d[i] = LeadPads.stepDone(p.getLong(K_DONE + id, 0L), r.get(id), now); }      // 0.155.0 CHEST3
        // was: return LeadPads.fill(d);      // 0.155.0 CHEST3 (was)
        return LeadPads.fill(d, st);      // 0.155.0 CHEST3
    }
    // was: static String progress(Context c) { try { return LeadPads.progress(done(c)); } catch (Throwable e) { return ""; } }      // 0.155.0 CHEST3 (was)
    static String progress(Context c) { try { return LeadPads.progress(done(c), steps(c)); } catch (Throwable e) { return ""; } }      // 0.155.0 CHEST3
    static void wantBack() { wantedMs = System.currentTimeMillis(); }

    static void open(EcgPage p, NewLookActivity a) {
        try {
            if (CopyB.B || CopyB.H) { new AlertDialog.Builder(a).setTitle(LeadPads.TITLE).setMessage(LeadPads.ONLY_A).setPositiveButton("OK", null).show(); return; }
            Dialog old = showing.get(); if (old != null && old.isShowing()) old.dismiss();
            Screen s = new Screen(p, a); showing = new WeakReference<>(s.d); s.d.show(); s.start();
        } catch (Throwable e) { try { a.toast("The gel-pad session could not open; the rest works."); } catch (Throwable ignored) { } }
    }

    /** Worker thread: which runs of the session are finished, the wire check, the straps of run 3. */
    static void read(Context app) {
        long now = System.currentTimeMillis(); File dir = LeadLink.dir(app); List<LeadPacket> all = LeadStore.all(dir);
        ran = LeadPads.ran(RunsAsk.finished(all, RunCheckLog.all(app)), now);
        try { readClips(app, all, now); } catch (Throwable ignored) { }      // 0.155.0 CHEST3
        try { left = LeadRebuild.find(app, now); } catch (Throwable ignored) { }      // 0.155.0 CHEST3
        long cutV = Math.max(0L, -prefs(app).getLong(K_DONE + LeadPads.S_V1, 0L)), cutW = Math.max(0L, -prefs(app).getLong(K_DONE + LeadPads.S_WIRE, 0L));      // 0.155.0 PADFRESH
        double[] ax = { Double.NaN, Double.NaN }; long[] at = { 0L, 0L }; LeadPacket v1 = null;
        // was: for (LeadPacket q : all) if (q != null && q.triAt > at[1] && "PDL1".equals(q.run) && now - q.triAt < LeadPads.SESSION_MS) at[1] = q.triAt;      // 0.155.0 PADFRESH (was)
        for (LeadPacket q : all) if (q != null && q.triAt > at[1] && "PDL1".equals(q.run) && q.triAt > cutW && now - q.triAt < LeadPads.SESSION_MS) at[1] = q.triAt;      // 0.155.0 PADFRESH
        for (LeadPacket q : all) if (q != null && q.triAt > at[0] && "L1".equals(q.run) && (at[1] == 0L || q.triAt < at[1]) && now - q.triAt < LeadPads.SESSION_MS) at[0] = q.triAt;
        for (int i = 0; i < 2; i++) if (at[i] > 0L) { List<LeadPacket> l = LeadStore.keyOf(all, (i == 0 ? "L1" : "PDL1") + "|" + at[i]); if (l.size() >= 2) try { SixLead.Result x = SixLead.join(l.toArray(new LeadPacket[0])); if (x.ok) ax[i] = LeadText.axisShown(x); } catch (RuntimeException ignored) { } }
        wire = LeadPads.wire(ax[0], ax[1]); wireBad = LeadPads.wireBad(ax[0], ax[1]);
        // was: Long own = ran.get(LeadPads.S_V1), again = ran.get(LeadPads.S_V1B); long first = own == null ? 0L : own;      // run 3 = the one from its own button, else the newest V1 that is not run 5      // 0.155.0 PADFRESH (was)
        long first = 0L, other = 0L; List<RunCheck.Rec> recs = RunCheckLog.all(app);      // run 3 = the NEWEST one from its own button, finished or not (before: the newest finished one, so a run 3 with a strap missing showed the old counts), else the newest V1 that is not run 5      // 0.155.0 PADFRESH
        // was: if (own == null) for (LeadPacket q : all) if (q != null && "PDV1".equals(q.run) && q.triAt > first && now - q.triAt < LeadPads.SESSION_MS && (again == null || q.triAt != again)) first = q.triAt;      // 0.155.0 PADFRESH (was)
        // 0.155.0 PADFRESH begin
        for (LeadPacket q : all) if (q != null && "PDV1".equals(q.run) && q.triAt > cutV && now - q.triAt < LeadPads.SESSION_MS) {
            RunCheck.Rec rr = RunCheck.find(recs, q.key()); String st = rr == null || rr.step == null ? "" : rr.step;
            if (LeadPads.S_V1.equals(st)) first = Math.max(first, q.triAt); else if (!LeadPads.S_V1B.equals(st)) other = Math.max(other, q.triAt);
        }
        first = Math.max(first, other);      // A did not start in the repeat: B and C carry no step
        // 0.155.0 PADFRESH end
        int[] n = { -1, -1, -1 }; for (LeadPacket q : all) if (q != null && "PDV1".equals(q.run) && q.triAt == first) { int k = "ABC".indexOf(q.letter); if (k >= 0) n[k] = q.cleanBeats; }
        straps = first == 0L ? "" : LeadPads.straps(n[0], n[1], n[2]); strapsBad = first != 0L && (n[0] < 80 || n[1] < 80 || n[2] < 80);
    }

    private static final class Screen {
        // was: final EcgPage p; final NewLookActivity a; final Dialog d; final LinearLayout col; final Handler h = new Handler(Looper.getMainLooper()); final Context app; final int n = LeadPads.STEPS.length;      // 0.155.0 CHEST3 (was)
        final EcgPage p; final NewLookActivity a; final Dialog d; final LinearLayout col; final Handler h = new Handler(Looper.getMainLooper()); final Context app; final int mode; final LeadPads.Step[] S; final int n;      // 0.155.0 CHEST3
        // was: final TextView[] ticks = new TextView[n]; final View[] cards = new View[n]; TextView head, waitLine, wireLine, strapLine, h10Line; volatile boolean alive = true; volatile String h10 = ""; boolean saidWait; int shown = -2;      // 0.155.0 CHEST3 (was)
        final TextView[] ticks, clipT; final View[] cards; TextView missBtn, leftBtn, leftLine; TextView head, waitLine, wireLine, strapLine, h10Line; volatile boolean alive = true; volatile String h10 = ""; boolean saidWait; int shown = -2;      // 0.155.0 CHEST3

        Screen(EcgPage pg, NewLookActivity act) {
            // was: p = pg; a = act; app = act.getApplicationContext(); col = new LinearLayout(a); d = RunUi.screen(a, "Straps A, B, C and the H10", "Gel-pad session", col);      // 0.155.0 CHEST3 (was)
            p = pg; a = act; app = act.getApplicationContext(); mode = mode(app); S = LeadPads.steps(mode); n = S.length; ticks = new TextView[n]; clipT = new TextView[n]; cards = new View[n]; col = new LinearLayout(a); d = RunUi.screen(a, "Straps A, B, C and the H10", "Gel-pad session", col);      // 0.155.0 CHEST3
            d.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() { @Override public void onDismiss(android.content.DialogInterface x) { alive = false; h.removeCallbacksAndMessages(null); } });
            // was: head = RunUi.t(a, "", 15, RunUi.TEAL, 600); col.addView(head, RunUi.lp(a, -1, -2, 14)); col.addView(RunUi.t(a, LeadPads.WHY, 13, RunUi.MUT, 400), RunUi.lp(a, -1, -2, 6));      // 0.155.0 CHEST3 (was)
            head = RunUi.t(a, "", 15, RunUi.TEAL, 600); col.addView(head, RunUi.lp(a, -1, -2, 14)); col.addView(RunUi.t(a, LeadPads.MODE_WHY[mode], 13, RunUi.MUT, 400), RunUi.lp(a, -1, -2, 6));      // 0.155.0 CHEST3
            for (int m = 0; m < LeadPads.MODES.length; m++) col.addView(choice(m), RunUi.lp(a, -1, -2, m == 0 ? 12 : 8));      // 0.155.0 CHEST3
            for (int i = 0; i < n; i++) { cards[i] = card(i); col.addView(cards[i], RunUi.lp(a, -1, -2, 12)); }
            col.addView(RunUi.button(a, "Start the session again", false, new Runnable() { @Override public void run() {
                // was: new AlertDialog.Builder(a).setTitle("Clear the ticks?").setMessage("Only the ticks and the timer go. No reading and no run is touched.").setPositiveButton("Clear", (x, y) -> { SharedPreferences.Editor e = prefs(a).edit().clear(); long now = System.currentTimeMillis(); for (String id : ran.keySet()) e.putLong(K_DONE + id, -now); e.apply(); saidWait = false; paint(); }).setNegativeButton("Cancel", null).show();      // 0.155.0 PADFRESH (was)
                new AlertDialog.Builder(a).setTitle("Clear the ticks?").setMessage("Only the ticks and the timer go. No reading and no run is touched.").setPositiveButton("Clear", (x, y) -> { SharedPreferences.Editor e = prefs(a).edit().clear().putInt(K_MODE, mode).putString(K_PLAN, prefs(a).getString(K_PLAN, "")); long now = System.currentTimeMillis(); for (LeadPads.Step[] z : new LeadPads.Step[][] { LeadPads.STEPS, LeadPads.ONE_STEPS, LeadPads.OWN_STEPS }) for (LeadPads.Step s : z) if (!s.run.isEmpty()) e.putLong(K_DONE + s.id, -now); e.apply(); saidWait = false; paint(); }).setNegativeButton("Cancel", null).show();      // 0.155.0 PADFRESH
            } }), RunUi.lp(a, -1, -2, 16));
            // was: col.addView(RunUi.t(a, "Research display, not a 12-lead ECG and not a diagnosis.", 11, RunUi.MUT, 400), RunUi.lp(a, -1, -2, 12));      // 0.155.0 CHEST3 (was)
            col.addView(RunUi.t(a, "Research display, not a medical 12-lead ECG and not a diagnosis.", 11, RunUi.MUT, 400), RunUi.lp(a, -1, -2, 12));      // 0.155.0 CHEST3
            paint();
        }

        private View card(final int i) {
            // was: final LeadPads.Step s = LeadPads.STEPS[i]; LinearLayout c = RunUi.glass(a, 20, 14);      // 0.155.0 CHEST3 (was)
            final LeadPads.Step s = S[i]; LinearLayout c = RunUi.glass(a, 20, 14);      // 0.155.0 CHEST3
            LinearLayout hr = RunUi.hrow(a); hr.addView(RunUi.t(a, s.title, 16.5f, RunUi.INK, 600), new LinearLayout.LayoutParams(0, -2, 1f));
            TextView tk = RunUi.t(a, "", 13, RunUi.INK, 600); tk.setGravity(Gravity.CENTER); tk.setPadding(RunUi.dp(a, 14), 0, RunUi.dp(a, 14), 0);
            tk.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { boolean was = done(a)[i]; long now = System.currentTimeMillis(); prefs(a).edit().putLong(K_DONE + s.id, was ? -now : now).apply(); paint(); } });
            ticks[i] = tk; hr.addView(tk, new LinearLayout.LayoutParams(-2, RunUi.dp(a, 44))); c.addView(hr, new LinearLayout.LayoutParams(-1, -2));
            for (String x : s.text) c.addView(RunUi.t(a, "\u2022  " + x, 14, RunUi.INK, 400), RunUi.lp(a, -1, -2, 8));
            // was: if ("ready".equals(s.id)) { try { View b = H10Panel.build(a); if (b != null) c.addView(b, RunUi.lp(a, -1, -2, 10)); } catch (Throwable ignored) { } h10Line = RunUi.t(a, "", 13, RunUi.GOLD, 600); c.addView(h10Line, RunUi.lp(a, -1, -2, 8)); }      // 0.155.0 CHEST3 (was)
            if (s.id.endsWith("ready")) { try { View b = H10Panel.build(a); if (b != null) c.addView(b, RunUi.lp(a, -1, -2, 10)); } catch (Throwable ignored) { } h10Line = RunUi.t(a, "", 13, RunUi.GOLD, 600); c.addView(h10Line, RunUi.lp(a, -1, -2, 8)); }      // 0.155.0 CHEST3
            if ("setup".equals(s.id)) picture(c, "PDV1");
            if (s.id.endsWith("_wire") || s.id.endsWith("_pads")) picture(c, mode == LeadPads.M_OWN ? LeadClip.OWN : s.id.endsWith("_wire") ? LeadClip.TEST : LeadClip.ONE);      // 0.155.0 CHEST3
            if (LeadPads.S_LEWIS.equals(s.id) || LeadPads.S_V2.equals(s.id) || s.more && !"PDV2".equals(s.run)) picture(c, s.run);
            // was: if ("setup".equals(s.id)) {      // 0.155.0 CHEST3 (was)
            if ("setup".equals(s.id) || s.id.endsWith("_lie")) {      // 0.155.0 CHEST3
                waitLine = RunUi.t(a, "", 15, RunUi.GOLD, 600); c.addView(waitLine, RunUi.lp(a, -1, -2, 10));
                c.addView(RunUi.button(a, "Start the 4 minutes", true, new Runnable() { @Override public void run() { prefs(a).edit().putLong(K_WAIT, System.currentTimeMillis()).apply(); saidWait = false; paint(); } }), RunUi.lp(a, -1, -2, 10));
            }
            // was: if (!s.run.isEmpty()) c.addView(RunUi.button(a, "Start run " + LeadPads.number(s), true, new Runnable() { @Override public void run() { go(s); } }), RunUi.lp(a, -1, -2, 12));      // 0.155.0 CHEST3 (was)
            if (LeadPads.missingStep(s.id)) { missBtn = RunUi.button(a, "", true, new Runnable() { @Override public void run() { go(s); } }); c.addView(missBtn, RunUi.lp(a, -1, -2, 12)); } else if (!s.run.isEmpty()) c.addView(RunUi.button(a, "Start run " + LeadPads.number(s), true, new Runnable() { @Override public void run() { go(s); } }), RunUi.lp(a, -1, -2, 12));      // 0.155.0 CHEST3
            if (LeadPads.XT.equals(s.id) || LeadPads.X1.equals(s.id) || LeadPads.O1.equals(s.id) || LeadPads.missingStep(s.id)) { clipT[i] = RunUi.t(a, "", 14.5f, RunUi.TEAL, 600); c.addView(clipT[i], RunUi.lp(a, -1, -2, 10)); }      // 0.155.0 CHEST3
            if (LeadPads.X1.equals(s.id) || LeadPads.O1.equals(s.id)) {      // 0.155.0 CHEST3
                leftLine = RunUi.t(a, "", 14, RunUi.INK, 400); c.addView(leftLine, RunUi.lp(a, -1, -2, 12)); leftBtn = RunUi.button(a, LeadRebuild.BUTTON, false, new Runnable() { @Override public void run() { rebuild(); } }); c.addView(leftBtn, RunUi.lp(a, -1, -2, 8)); leftLine.setVisibility(View.GONE); leftBtn.setVisibility(View.GONE);      // 0.155.0 CHEST3
            }      // 0.155.0 CHEST3
            if (LeadPads.S_WIRE.equals(s.id)) { wireLine = RunUi.t(a, "", 13.5f, RunUi.TEAL, 600); c.addView(wireLine, RunUi.lp(a, -1, -2, 10)); }
            if (LeadPads.S_V1.equals(s.id)) { strapLine = RunUi.t(a, "", 13.5f, RunUi.TEAL, 600); c.addView(strapLine, RunUi.lp(a, -1, -2, 10)); }
            if (s.id.endsWith("_look")) c.addView(RunUi.button(a, "See the 12 leads", true, new Runnable() { @Override public void run() { Lead12Page.open(a, null); } }), RunUi.lp(a, -1, -2, 12));      // 0.155.0 CHEST3
            return c;
        }
    // 0.155.0 CHEST3 begin
        private View choice(final int m) {
            final boolean on = m == mode; final TextView x = RunUi.t(a, (on ? "\u25cf  " : "\u25cb  ") + LeadPads.MODES[m], 15, on ? RunUi.INK : RunUi.MUT, 600); x.setGravity(Gravity.CENTER_VERTICAL); x.setPadding(RunUi.dp(a, 16), 0, RunUi.dp(a, 16), 0); x.setMinHeight(RunUi.dp(a, 48));
            x.setBackground(RunUi.round(a, on ? HealthViews.alpha(RunUi.TEAL, 0.12f) : 0x0DFFFFFF, 20, on ? RunUi.TEAL : 0x33FFFFFF)); x.setContentDescription(LeadPads.MODES[m] + (on ? ", chosen" : ", double-tap to choose"));
            x.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { if (on) return; prefs(a).edit().putInt(K_MODE, m).apply(); d.dismiss(); open(p, a); } }); return x;
        }
        /** The places a missing-places recording takes: the arm pad first for One clip. */
        private String[] rest() { List<String> l = new java.util.ArrayList<>(missing); if (mode == LeadPads.M_ONE && !l.isEmpty()) l.add(0, LeadClip.ARM); return l.toArray(new String[0]); }
        /** A recording that was cut off (app closed in the middle): made from its stored raw data, off the main thread. */
        private void rebuild() {
            final LeadRebuild.Left x = left; if (x == null || !making.isEmpty()) return; making = "Working it out\u2026"; paint();
            new Thread(new Runnable() { @Override public void run() { int n = 0; try { n = LeadRebuild.make(app, x); } catch (Throwable ignored) { } making = ""; left = null; readKey = ""; try { read(app); } catch (Throwable ignored) { } final int k = n; h.post(new Runnable() { @Override public void run() { if (alive && !a.isFinishing()) { a.toast(k > 0 ? "Strap A's part is made. If B or C is missing, open its app once: it sends its part by itself." : LeadRebuild.NOTHING); paint(); } } }); } }, "lead-rebuild").start();
        }
        private void clipLines() {
            if (leftBtn != null) { LeadRebuild.Left x = left; boolean show = x != null && LeadClip.own(x.run) == (mode == LeadPads.M_OWN); leftLine.setText(!making.isEmpty() ? making : show ? LeadRebuild.line(x, java.util.TimeZone.getDefault()) : ""); leftLine.setVisibility(show || !making.isEmpty() ? View.VISIBLE : View.GONE); leftBtn.setVisibility(show && making.isEmpty() ? View.VISIBLE : View.GONE); }
            boolean mine = clipMs > 0L && clipOwn == (mode == LeadPads.M_OWN); for (int i = 0; i < n; i++) { TextView x = clipT[i]; if (x == null) continue; String id = S[i].id, s; int c = RunUi.TEAL;
                if (LeadPads.XT.equals(id)) { s = test; c = testState < 0 ? RunUi.GOLD : testState == LeadClip.GO ? RunUi.TEAL : RunUi.ROSE; } else if (LeadPads.missingStep(id)) { s = !mine || missing.isEmpty() ? "Nothing to do here now." : ""; c = RunUi.MUT; } else { s = mine ? clipHead : ""; c = clipOk && missing.isEmpty() ? RunUi.TEAL : RunUi.GOLD; }
                x.setText(s); x.setTextColor(c); x.setVisibility(s.isEmpty() ? View.GONE : View.VISIBLE); }
            if (missBtn != null) { boolean show = mine && !missing.isEmpty(); missBtn.setVisibility(show ? View.VISIBLE : View.GONE); if (show) { StringBuilder b = new StringBuilder(); for (String q : missing) b.append(b.length() == 0 ? "" : ", ").append(LeadClip.place(q)); missBtn.setText("Record " + b); missBtn.setContentDescription(missBtn.getText()); } }
        }
    // 0.155.0 CHEST3 end
        private void picture(LinearLayout c, String run) { LeadPadsView v = new LeadPadsView(a); v.setRun(run); int w = a.getResources().getDisplayMetrics().widthPixels - RunUi.dp(a, 64); c.addView(v, RunUi.lp(a, -1, LeadPadsView.heightFor(w), 10)); }

        private void go(LeadPads.Step s) {
            try {
                if (p.isRunning()) { a.toast("A reading is running. It must end before a run starts."); return; }
                if (LeadPage.flying()) { a.toast("A run is on: start the next one when it has ended."); return; }
                // was: d.dismiss(); LeadPage.startFromProcedure(p, a, s.run, s.id);      // 0.155.0 CHEST3 (was)
                LeadClip.want(LeadPads.missingStep(s.id) ? rest() : null); d.dismiss(); if (!LeadPage.startFromProcedure(p, a, s.run, s.id)) LeadClip.want(null);      // 0.155.0 CHEST3
            } catch (Throwable e) { try { a.toast("The run could not start: " + e.getClass().getSimpleName()); } catch (Throwable ignored) { } }
        }

        void paint() {
            // was: boolean[] dn = done(a); int next = LeadPads.next(dn); head.setText(LeadPads.progress(dn)); long now = System.currentTimeMillis();      // 0.155.0 CHEST3 (was)
            boolean[] dn = done(a); int next = LeadPads.next(dn, S); head.setText(LeadPads.progress(dn, S)); long now = System.currentTimeMillis();      // 0.155.0 CHEST3
            for (int i = 0; i < n; i++) {
                ticks[i].setText(dn[i] ? "\u2713 Done" : "\u25cb Done"); ticks[i].setTextColor(dn[i] ? RunUi.DARK : RunUi.INK); ticks[i].setBackground(RunUi.round(a, dn[i] ? RunUi.TEAL : 0x0DFFFFFF, 20, dn[i] ? 0 : 0x33FFFFFF));
                // was: ticks[i].setContentDescription(LeadPads.STEPS[i].title + (dn[i] ? ", done. Double-tap to undo." : ", not done. Double-tap when done.")); cards[i].setAlpha(dn[i] ? 0.6f : 1f);      // 0.155.0 CHEST3 (was)
                ticks[i].setContentDescription(S[i].title + (dn[i] ? ", done. Double-tap to undo." : ", not done. Double-tap when done.")); cards[i].setAlpha(dn[i] ? 0.6f : 1f);      // 0.155.0 CHEST3
                if (next != shown) cards[i].setBackground(i == next ? RunUi.round(a, HealthViews.alpha(RunUi.TEAL, 0.07f), 20, HealthViews.alpha(RunUi.TEAL, 0.5f)) : HealthViews.glass(a, 20));
            }
            shown = next;
            long w = prefs(a).getLong(K_WAIT, 0L); boolean on = w > 0L && now - w < LeadPads.SESSION_MS, over = on && now - w >= LeadPads.WAIT_MS; long left = (LeadPads.WAIT_MS - (now - w) + 999L) / 1000L;
            // was: waitLine.setText(!on ? "Then wait 4 minutes, lying still." : over ? "4 minutes are up. Start run 3." : String.format(java.util.Locale.UK, "%d:%02d left. Lie still.", left / 60, left % 60)); waitLine.setTextColor(over ? RunUi.TEAL : RunUi.GOLD);      // 0.155.0 CHEST3 (was)
            waitLine.setText(!on ? "Then wait 4 minutes, lying still." : over ? "4 minutes are up. Start run " + (mode == LeadPads.M_ONE ? 2 : mode == LeadPads.M_OWN ? 1 : 3) + "." : String.format(java.util.Locale.UK, "%d:%02d left. Lie still.", left / 60, left % 60)); waitLine.setTextColor(over ? RunUi.TEAL : RunUi.GOLD);      // 0.155.0 CHEST3
            // was: if (over && !saidWait && now - w - LeadPads.WAIT_MS < 60000L) { saidWait = true; try { if (LeadPage.voiceOn(a)) p.speak("Four minutes are up. Start run three.", true); } catch (Throwable ignored) { } }      // 0.155.0 CHEST3 (was)
            if (over && !saidWait && now - w - LeadPads.WAIT_MS < 60000L) { saidWait = true; try { if (LeadPage.voiceOn(a)) p.speak("Four minutes are up. Start run " + (mode == LeadPads.M_ONE ? "two." : mode == LeadPads.M_OWN ? "one." : "three."), true); } catch (Throwable ignored) { } }      // 0.155.0 CHEST3
            // was: wireLine.setText(wire); wireLine.setTextColor(wireBad ? RunUi.ROSE : RunUi.TEAL); wireLine.setVisibility(wire.isEmpty() ? View.GONE : View.VISIBLE);      // 0.155.0 CHEST3 (was)
            clipLines(); if (wireLine != null) { wireLine.setText(wire); wireLine.setTextColor(wireBad ? RunUi.ROSE : RunUi.TEAL); wireLine.setVisibility(wire.isEmpty() ? View.GONE : View.VISIBLE); }      // 0.155.0 CHEST3
            // was: strapLine.setText(straps); strapLine.setTextColor(strapsBad ? RunUi.ROSE : RunUi.TEAL); strapLine.setVisibility(straps.isEmpty() ? View.GONE : View.VISIBLE);      // 0.155.0 CHEST3 (was)
            if (strapLine != null) { strapLine.setText(straps); strapLine.setTextColor(strapsBad ? RunUi.ROSE : RunUi.TEAL); strapLine.setVisibility(straps.isEmpty() ? View.GONE : View.VISIBLE); }      // 0.155.0 CHEST3
            if (h10Line != null) { h10Line.setText(h10); h10Line.setVisibility(h10.isEmpty() ? View.GONE : View.VISIBLE); }
        }

        void start() {
            final Runnable tick = new Runnable() { @Override public void run() {
                if (!alive || !d.isShowing()) { alive = false; return; }
                if (a.isFinishing() || a.isDestroyed()) { alive = false; try { d.dismiss(); } catch (Throwable ignored) { } return; }
                try { paint(); } catch (Throwable ignored) { } h.postDelayed(this, 1000L);
            } };
            h.post(tick);
            new Thread(new Runnable() { @Override public void run() {
                for (int k = 0; alive && !a.isFinishing() && !a.isDestroyed(); k++) {
                    try { String s = H10Control.status(app); h10 = s == null ? "" : s; if (k % 5 == 0) read(app); } catch (Throwable ignored) { }
                    try { Thread.sleep(2000L); } catch (InterruptedException e) { return; }
                }
            } }, "lead-pads").start();
        }
    }
}
