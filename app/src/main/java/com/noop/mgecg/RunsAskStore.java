package com.noop.mgecg;

// FILE VERSION 0.154.0 (24 Dec 2026): (PADS) the gel-pad card keeps its own Done tick, apart from the old fingertip evening's.
// FILE VERSION 0.151.1 (23 Dec 2026): (ASK) what RunsAsk counts from, read on worker threads: the lead packets and the run log of copy A, the reading notes (cell steps, rung), the evening's own ticks and his
//   marks. The packets and the notes are read again only when their files changed. Own preferences 'runs_ask' (marks, runs that must outlive the packet folder, Today's times). Copy A only. No strap command.

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class RunsAskStore {
    private RunsAskStore() { }

    static final String PREFS = "runs_ask", K_KEPT = "kept", K_ON = "on_", K_FROM = "from_", K_SHOWN = "today_shown", K_HIDE = "today_hide";

    private static final class Seen { List<RunsAsk.Run> runs = new ArrayList<>(); List<RunsAsk.Step> steps = new ArrayList<>(); Map<String, Integer> held = new HashMap<>(); }
    private static volatile Seen seen; private static volatile long at;
    private static long sig = -1L, noteSig = -1L; private static List<LeadPacket> packets = new ArrayList<>();

    static boolean here() { return !CopyB.B && !CopyB.H; }
    static SharedPreferences prefs(Context c) { return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE); }
    static boolean ready() { return seen != null; }

    /** Worker thread. */
    static synchronized void load(Context app) {
        if (!here() || app == null) return;
        try {
            Seen old = seen, s = new Seen(); File dir = LeadLink.dir(app); File[] fs = dir.listFiles(); long g = 1L; if (fs != null) for (File f : fs) if (f.getName().endsWith(".bin")) g += 1000003L + f.lastModified() + f.length();
            if (g != sig) { packets = LeadStore.all(dir); for (LeadPacket p : packets) { p.avgUv = null; p.beatS = null; } sig = g; }      // only the head of a packet is needed here
            File ext = app.getExternalFilesDir(null), nf = ext == null ? null : new File(ext, "reading_notes.csv"); long n = nf == null ? 0L : nf.length() * 31L + nf.lastModified();
            if (old != null && n == noteSig) { s.steps = old.steps; s.held = old.held; }
            else {
                Map<Long, Map<String, String>> notes = ReadingNotes.all(ext); s.steps = RunsAsk.steps(notes);
                for (Map<String, String> m : notes.values()) { String r = m.get("lead_run"), t = m.get("lead_protocol"); if (r == null || t != null && !t.isEmpty()) continue; Integer k = s.held.get(r); s.held.put(r, k == null ? 1 : k + 1); }
                noteSig = n;
            }
            SharedPreferences p = prefs(app); String kept = p.getString(K_KEPT, ""); List<RunsAsk.Run> fin = RunsAsk.finished(packets, RunCheckLog.all(app)); s.runs = fin;
            long now = System.currentTimeMillis(), eve = RunsAsk.eveningDone(fin, 0L);
            RunsAsk.In in = in(app, s); long from = in.from("evening"); if (RunsAsk.eveningDone(fin, from) == 0L && RunsAsk.evening(fin, in.evening, from, now) >= 3) eve = Math.max(in.evening[0], Math.max(in.evening[1], in.evening[2]));      // his ticks fade after 6 hours: a whole evening is kept
            String k = RunsAsk.keep(kept, fin, eve); if (!k.equals(kept)) p.edit().putString(K_KEPT, k).apply();
            s.runs = new ArrayList<>(fin); s.runs.addAll(RunsAsk.kept(k)); seen = s; at = now;
        } catch (Throwable ignored) { if (seen == null) seen = new Seen(); }
    }

    /** Reads again on a thread of its own when the last read is older than maxAge, then runs done on the main thread. */
    static void refresh(Context c, long maxAge, final Runnable done) {
        if (!here()) return; final Context app = c.getApplicationContext(); if (seen != null && Math.abs(System.currentTimeMillis() - at) < maxAge) return;
        at = System.currentTimeMillis();
        new Thread(new Runnable() { @Override public void run() { load(app); if (done != null) new Handler(Looper.getMainLooper()).post(new Runnable() { @Override public void run() { try { done.run(); } catch (Throwable ignored) { } } }); } }, "runs-ask").start();
    }

    // ------------------------------------------------------------------ memory and preferences only
    static RunsAsk.In in(Context c) { return in(c, seen); }
    private static RunsAsk.In in(Context c, Seen s) {
        RunsAsk.In in = new RunsAsk.In(); if (s != null) { in.runs = s.runs; in.steps = s.steps; in.held = s.held; }
        try {
            SharedPreferences p = prefs(c), t = RunsToDoPage.prefs(c), e = LeadEveningPage.prefs(c); long now = System.currentTimeMillis();
            // was: for (RunsToDo.Card k : RunsToDo.CARDS) in.marks.put(k.id, new long[] { t.getBoolean(RunsToDo.K_DONE + k.id, false) ? 1L : 0L, p.getLong(K_FROM + k.id, 0L) });      // 0.154.0 PADS (was)
            for (RunsToDo.Card k : RunsToDo.CARDS) in.marks.put(k.id, new long[] { t.getBoolean(RunsToDo.K_DONE + LeadPads.cardKey(k.id), false) ? 1L : 0L, p.getLong(K_FROM + LeadPads.cardKey(k.id), 0L) });      // 0.154.0 PADS
            for (String r : RunsAsk.RUNGS) in.marks.put(r, new long[] { p.getLong(K_ON + r, 0L), p.getLong(K_FROM + r, 0L) });
            String[] st = { "r1", "r2", "r4" }; for (int i = 0; i < 3; i++) { long ms = e.getLong(LeadEvening.K_DONE_MS + st[i], 0L); in.evening[i] = e.getBoolean(LeadEvening.K_DONE + st[i], false) && LeadEvening.fresh(ms, now) ? ms : 0L; }
        } catch (Throwable ignored) { }
        return in;
    }
    static List<RunsAsk.Item> items(Context c) { return RunsAsk.items(in(c), System.currentTimeMillis()); }
    static boolean[] done(Context c) { return RunsAsk.done(items(c)); }
    static String progress(Context c) { return ready() ? RunsAsk.progress(items(c)) : RunsAsk.LOOKING; }
    static String line(Context c) { return ready() ? RunsAsk.line(items(c)) : RunsAsk.LOOKING; }

    /** His tap on a card's Done. */
    static void tapCard(Context c, String id, boolean shownDone) {
        RunsAsk.In in = in(c); boolean byApp = RunsAsk.heldOf(in, id, System.currentTimeMillis()) >= RunsAsk.wantOf(id); long[] m = RunsAsk.tap(shownDone, byApp, in.marks.get(id), System.currentTimeMillis());
        // was: RunsToDoPage.prefs(c).edit().putBoolean(RunsToDo.K_DONE + id, m[0] > 0L).apply(); prefs(c).edit().putLong(K_FROM + id, m[1]).apply();      // 0.154.0 PADS (was)
        RunsToDoPage.prefs(c).edit().putBoolean(RunsToDo.K_DONE + LeadPads.cardKey(id), m[0] > 0L).apply(); prefs(c).edit().putLong(K_FROM + LeadPads.cardKey(id), m[1]).apply();      // 0.154.0 PADS
    }
    /** His tap on a rung of the step test. */
    static void tapRung(Context c, String id) {
        RunsAsk.In in = in(c); long[] m = RunsAsk.tap(RunsAsk.rungHeld(in, id), RunsAsk.rungSeen(in, id), in.marks.get(id), System.currentTimeMillis());
        prefs(c).edit().putLong(K_ON + id, m[0]).putLong(K_FROM + id, m[1]).apply();
    }
}
