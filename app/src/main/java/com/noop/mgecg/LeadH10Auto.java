package com.noop.mgecg;

// FILE VERSION 0.153.0 (24 Dec 2026): (BELT) holds / uses: the live body asks them before it switches its own belt off. Nothing else changes.
// FILE VERSION 0.151.0 (23 Dec 2026): (H10AUTO) a lead run in copy A follows the switch 'Record the H10 with each ECG reading': the H10 is started when the run is armed (30 s before the shared start) and
//   stopped 20 s after the last strap has stopped. An H10 that was already on is left alone. Not recording at the start = the search ends and the run goes on without it; nothing here delays, stops or
//   changes a run. The switch itself is still turned off for the run in every copy (LeadRun.forceSettings: copies B and C must never take the one H10 from A), and a reading whose H10 came from here is
//   marked lead_h10_auto = 1 so the professional PDF gets no extra page (ProReportMaker). Starts and stops only through H10Control. NOT RUN ON A DEVICE.

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import java.io.File;
import java.lang.ref.WeakReference;

final class LeadH10Auto {
    private LeadH10Auto() { }

    private static Handler H; private static H10AutoRule.State st; private static boolean said, runWanted; private static long runAt; private static String runCode = "";
    private static WeakReference<NewLookActivity> act = new WeakReference<>(null); private static Context app;
    private static Handler h() { if (H == null) H = new Handler(Looper.getMainLooper()); return H; }

    /** His switch: while a lead run holds the settings, the value it keeps for him (LeadRun.forceSettings). */
    static boolean switchOn(Context c) {
        SharedPreferences p = c.getSharedPreferences(LeadRun.PREFS, Context.MODE_PRIVATE);
        return p.getLong(LeadRun.SAVED_MS, 0L) > 0L ? p.getBoolean("lead_saved_h10", false) : p.getBoolean("h10_with_reading", false);
    }

    /** A lead run was armed in copy A for this shared start (main thread). Never throws. */
    static void armed(NewLookActivity a, String run, long triAt) {
        try {
            if (CopyB.B || CopyB.H || a == null || triAt <= 0L) return;
            app = a.getApplicationContext(); act = new WeakReference<>(a); runAt = triAt; runCode = run == null ? "" : run; said = false;
            runWanted = switchOn(app);
            if (st != null) { if (PolarH10.wanted) st = new H10AutoRule.State(triAt); else st = null; }      // still on from the run before: it is kept for this one
            if (st == null && runWanted && !PolarH10.wanted && H10Control.essentialMissing(app).isEmpty()) {
                H10Control.start(app);
                if (PolarH10.wanted) st = new H10AutoRule.State(triAt);
            }
            LeadLink.log(app, "LEAD_H10_AUTO run=" + runCode + " switch=" + (runWanted ? "on" : "off") + " started=" + (st != null ? 1 : 0));
            h().removeCallbacks(TICK); h().postDelayed(TICK, 500L);
        } catch (Throwable ignored) { }
    }

    private static final Runnable TICK = new Runnable() { @Override public void run() { try { tick(); } catch (Throwable ignored) { } } };

    private static void tick() {
        long now = System.currentTimeMillis(); NewLookActivity a = act.get();
        boolean live = a != null && !a.isFinishing() && !a.isDestroyed(), arm = live && a.leadTriAt() == runAt;
        if (!said && live && arm && runAt - now <= H10AutoRule.SAY_MS) { said = true; String l = line(app, now); if (!l.isEmpty()) a.toast(l + "."); }
        if (st != null) {
            PolarH10.keepEcgFor(45000L);      // with 'H10 ECG files: only during readings' the ECG is written for the run too (as the reading page keeps it), so it is not taken for an H10 that was not found
            if (!PolarH10.wanted) { st = null; LeadLink.log(app, "LEAD_H10_AUTO let_go why=stopped_by_hand"); }
            else {
                boolean rec = H10Control.recording(app), on = LeadRun.active() || !LeadRun.stillRecording(runCode, "", runAt, "ABC").isEmpty();
                String why = H10AutoRule.step(st, now, arm, rec, on, LeadRun.capS(TriGo.STOP_S) * 1000L);
                if (!why.isEmpty()) { st = null; H10Control.stop(app); LeadLink.log(app, "LEAD_H10_AUTO stopped why=" + why + " run=" + runCode); }
            }
        }
        if (st != null || (live && arm && now < runAt)) h().postDelayed(TICK, 1000L);
    }

    /** The line for the Lead runs page before the start; "" = nothing to say. Memory and the switch only. */
    static String line(Context c, long now) {
        try {
            if (CopyB.B || CopyB.H) return "";
            boolean rec = H10Control.recording(c), want = runAt > now ? runWanted : switchOn(c);
            return H10AutoRule.line(want, st != null, rec, rec || !want || H10Control.essentialMissing(c).isEmpty(), runAt - now);
        } catch (Throwable e) { return ""; }
    }

    // 0.153.0 BELT begin
    /** True while a lead run started the H10 and will stop it. */
    static boolean holds() { return st != null; }
    private static long usedMs;
    /** True while a lead run this copy was told of is armed or records, and 20 s after it: the live body must not switch its own belt off then. */
    static boolean uses(long now) {
        try {
            if (runAt <= 0L) return false;
            NewLookActivity a = act.get(); boolean u;
            if (now < runAt) u = a != null && !a.isFinishing() && !a.isDestroyed() && a.leadTriAt() == runAt;
            else u = now <= runAt + LeadRun.capS(TriGo.STOP_S) * 1000L + H10AutoRule.CAP_EXTRA_MS && (now < runAt + H10AutoRule.START_GRACE_MS || LeadRun.active() || !LeadRun.stillRecording(runCode, "", runAt, "ABC").isEmpty());
            if (u) usedMs = now;
            return u || usedMs > 0L && now - usedMs < H10AutoRule.TAIL_MS && now >= usedMs;
        } catch (Throwable e) { return false; }
    }
    // 0.153.0 BELT end
    /** True while the H10 of the run with this shared start was started here. */
    static boolean ours(long triAt) { return st != null && triAt > 0L && st.triAt == triAt; }

    /** True for a reading whose H10 recording was started by its lead run: the professional PDF then makes no H10 page, as when the switch was off for a run. */
    static boolean noPage(File dir, double readingStart) {
        try { java.util.Map<String, String> n = ReadingNotes.forReading(dir, (long) readingStart); return n != null && "1".equals(n.get("lead_h10_auto")); } catch (Throwable e) { return false; }
    }
}
