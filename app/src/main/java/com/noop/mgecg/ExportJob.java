package com.noop.mgecg;

// FILE VERSION 0.123.0 (8 Dec 2026): NEW (EXPORTFIX). The one export being made: started from the Export screen, run by ExportService (a foreground job, so leaving the
//   screen or the app does not stop it), its progress kept here as one small immutable snapshot. The screen and the notification read the snapshot; nothing on the screen
//   waits for the export. The running flag is cleared in a finally block, and a new screen clears a flag whose thread is gone (0.122.0's static 'making' could stay set).

import android.content.Context;

import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;

final class ExportJob {
    private ExportJob() {}

    /** What the export is doing: immutable, swapped whole. */
    static final class Snap {
        final boolean running, ok;
        final int part, parts, pct;
        final String what, scope, id, result, zipUri;
        final long updatedMs;
        Snap(boolean running, int part, int parts, int pct, String what, String scope, String id, String result, String zipUri, boolean ok, long updatedMs) {
            this.running = running; this.part = part; this.parts = parts; this.pct = pct; this.what = what == null ? "" : what; this.scope = scope == null ? "" : scope;
            this.id = id; this.result = result == null ? "" : result; this.zipUri = zipUri; this.ok = ok; this.updatedMs = updatedMs;
        }
    }

    /** Told on the export's thread (at most every NOTIFY_MS, and at every new part and at the end): post to the screen, never work there. */
    interface Listener { void changed(Snap s); }

    static final long NOTIFY_MS = 250L, START_GRACE_MS = 20000L;
    private static final AtomicBoolean RUNNING = new AtomicBoolean(false);
    private static final CopyOnWriteArrayList<Listener> LISTENERS = new CopyOnWriteArrayList<>();
    private static volatile Snap snap = new Snap(false, 0, 0, 0, "", "", null, "", null, false, 0L);
    private static volatile Thread worker;
    private static volatile String currentId;
    private static volatile long startMs, lastNotifyMs;

    static Snap snapshot() { return snap; }
    static void addListener(Listener l) { if (l != null) LISTENERS.addIfAbsent(l); }
    static void removeListener(Listener l) { LISTENERS.remove(l); }

    /** True while the export with this id is being made by a live thread (ExportCatalog.list marks a 'making' row failed otherwise). */
    static boolean makes(String id) {
        Thread w = worker;
        if (!RUNNING.get() || id == null) return false;
        if (w == null) return System.currentTimeMillis() - startMs < START_GRACE_MS && (currentId == null || id.equals(currentId));
        return w.isAlive() && id.equals(currentId);
    }

    /** A new screen: a flag left set by a thread that is gone (or a start that never ran) is cleared. Pure apart from the clock. */
    static void resetIfStale() {
        Thread w = worker;
        if (RUNNING.get() && ((w != null && !w.isAlive()) || (w == null && System.currentTimeMillis() - startMs > START_GRACE_MS))) {
            RUNNING.set(false);
            worker = null; currentId = null;
            Snap s = snap;
            snap = new Snap(false, s.part, s.parts, s.pct, s.what, s.scope, s.id, "The last export stopped before it was finished.", null, false, System.currentTimeMillis());
        }
    }

    /** Starts an export (ExportService, foreground). False when one is already being made. */
    static boolean start(Context c, final SummaryExport.Options o) {
        if (!RUNNING.compareAndSet(false, true)) return false;
        startMs = System.currentTimeMillis();
        String scope = ExportCatalog.scopeText(o.days, o.analysis) + (o.raw && !o.analysis ? ", with raw" : "");
        publish(new Snap(true, 0, SummaryExport.parts(o).length, 0, "starting", scope, null, "", null, false, startMs), true);
        final Context app = c.getApplicationContext();
        if (!ExportService.start(app, o)) {                                        // no foreground service (refused): a plain thread, as before 0.123.0
            new Thread(new Runnable() { @Override public void run() { runNow(app, o, null); } }, "export-make").start();
        }
        return true;
    }

    /** Called by ExportCatalog.begin with the new export's id. */
    static void named(String id) { currentId = id; Snap s = snap; snap = new Snap(s.running, s.part, s.parts, s.pct, s.what, s.scope, id, s.result, null, false, System.currentTimeMillis()); }

    /** Runs the export on the calling thread (ExportService's worker). The flag is cleared in finally, whatever happens. */
    static SummaryExport.Result runNow(Context app, SummaryExport.Options o, final Listener notifier) {
        worker = Thread.currentThread();
        RUNNING.set(true);
        final String scope = snap.scope;
        if (notifier != null) addListener(notifier);
        SummaryExport.Result r = null;
        try {
            r = SummaryExport.run(app, o, new SummaryExport.Progress() {
                int k, n; String what = "";
                @Override public void part(int kk, int nn, String w) { k = kk; n = nn; what = w; publish(new Snap(true, k, n, 0, w, scope, currentId, "", null, false, System.currentTimeMillis()), true); }
                @Override public void pct(int p) {
                    long now = System.currentTimeMillis();
                    if (now - lastNotifyMs < NOTIFY_MS) { snap = new Snap(true, k, n, p, what, scope, currentId, "", null, false, now); return; }
                    publish(new Snap(true, k, n, p, what, scope, currentId, "", null, false, now), true);
                }
            });
        } catch (Throwable t) {
            r = new SummaryExport.Result();
            r.note = "Export stopped: " + (t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage());
        } finally {
            boolean ok = r != null && !r.uris.isEmpty();
            String zip = ok ? r.uris.get(0).toString() : null;
            String id = currentId;
            worker = null; currentId = null;
            RUNNING.set(false);
            publish(new Snap(false, snap.parts, snap.parts, 100, "", scope, id, r == null ? "Export stopped" : r.note, zip, ok, System.currentTimeMillis()), true);
            if (notifier != null) removeListener(notifier);
        }
        return r;
    }

    private static void publish(Snap s, boolean tell) {
        snap = s;
        if (!tell) return;
        lastNotifyMs = s.updatedMs;
        for (Listener l : LISTENERS) { try { l.changed(s); } catch (Throwable ignored) { } }
    }

    /** The status line for a snapshot. Pure. */
    static String statusText(Snap s) {
        if (s == null) return "";
        if (s.running) {
            if (s.part <= 0) return "Starting the export (" + s.scope + ")…";
            return "Making the export (" + s.scope + "): part " + s.part + " of " + s.parts + ", " + s.what + (s.pct > 0 ? ", " + s.pct + " %" : "")
                    + ". You can leave this screen: a notification says when it is saved, with Send.";
        }
        return s.result;
    }
}
