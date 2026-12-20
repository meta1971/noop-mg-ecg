package com.noop.mgecg;

// FILE VERSION 0.147.0 (19 Dec 2026): (FINAL L1, REVIEW-FINAL, 20 Dec) end147 stops the service only when the decided next step is 'stop': a foreground hand-over that throws while another job runs no longer falls through to stopForeground / stopSelfResult (that job's own end147 stops it).
// FILE VERSION 0.147.0 (19 Dec 2026): (FINAL NIT-4, REVIEW-CODE-2, 20 Dec) when the usual export ends while an export-of-everything job runs, the notification handed back names that job's kind (handText147): copy A 'Still writing the zip', copy B / C 'Still making this copy's files for copy A' (was the copy A text on B / C too).
// FILE VERSION 0.147.0 (19 Dec 2026): (FINAL RISK-1, REVIEW-CODE-2, 20 Dec) every start counts its job with its start id (begin147) BEFORE startForeground, a refused foreground start gives it back through end147, and end147 decides, hands the foreground over and stops all inside synchronized (JOBS147), stopping with stopSelfResult(the newest start id): a job ending in the same instant as a new start can no longer stop the service under it.
// FILE VERSION 0.147.0 (19 Dec 2026): (E1) two more start modes beside the usual export, which is unchanged: extra exall_choice = copy A's export of everything (ExportAll.runA), extra exall_req = a copy B / C part for copy A's request (ExportAll.serve, started only from the lead-link receiver); each in the foreground with a timed partial wake lock (25 min at most), its own notifications (4113 / 4114) and stopSelf(startId). (FGS, CRASHLOG) the usual export and the export of everything count as jobs of this one service: only the last to end leaves the foreground and stops it, one ending while the other runs hands the foreground to the other's notification (E1 risk, AUDIT-STABLE); CrashLog.install at each start (S3). (REVIEW-CODE BUG-1) the job counts are static; a second export of everything, or one while a usual export runs, is refused after its foreground start and ends through the counter (the running job keeps the service).
// FILE VERSION 0.123.0 (8 Dec 2026): NEW (EXPORTFIX). The export runs in a foreground service (as the daily backup does), so it goes on when the Export screen or the
//   app is left; the notification shows 'part k of n' and, when the export is saved, offers Send (the share sheet for the zip) and opens the app on a tap.

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.net.Uri;
import android.os.Build;
import android.os.IBinder;

public class ExportService extends Service {
    static final String CHANNEL = "export";
    static final int ID = 4110, ID_DONE = 4111;
    static final long NOTE_MS = 1000L;

    @Override public IBinder onBind(Intent i) { return null; }

    /** Starts the service with the export's options; false when Android refused (the caller then runs it on a plain thread). */
    static boolean start(Context c, SummaryExport.Options o) {
        try {
            Intent i = new Intent(c, ExportService.class).putExtra("days", o.days).putExtra("raw", o.raw).putExtra("analysis", o.analysis);
            if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i); else c.startService(i);
            return true;
        } catch (Throwable t) { return false; }
    }

    @Override public int onStartCommand(Intent in, int flags, int startId) {
        CrashLog.install(getApplicationContext());      // 0.147.0 CRASHLOG (AUDIT-STABLE S3): the export service (usual export, export of everything, a B / C part) records an uncaught crash
        final Context c = getApplicationContext();
        if (in != null && (in.hasExtra(ExportAll.X_CHOICE) || in.hasExtra(ExportAll.X_REQ))) return exportAll147(c, in, startId);      // 0.147.0 E1: the export of everything (A) or a copy's part for it (B / C)
        final SummaryExport.Options o = new SummaryExport.Options();
        if (in != null) { o.days = in.getIntExtra("days", 1); o.raw = in.getBooleanExtra("raw", false); o.analysis = in.getBooleanExtra("analysis", false); }
        channel(c);
        begin147(false, startId);      // 0.147.0 FGS: the usual export counts as a job (FINAL RISK-1: counted, with its start id, before startForeground, so a job ending meanwhile never stops the service under it)
        try {
            Notification n = build(c, "Making the MG export", "Starting…", true, null, null);
            if (Build.VERSION.SDK_INT >= 29) startForeground(ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC); else startForeground(ID, n);
        } catch (Throwable t) {
            new Thread(new Runnable() { @Override public void run() { ExportJob.runNow(c, o, null); } }, "export-make").start();      // runs without the notification
            // was: stopSelf();      // 0.147.0 FGS (was)
            end147(c, false);      // 0.147.0 FGS: not while the export of everything runs in this service (FINAL RISK-1: the count taken above is given back, the stop under the lock)
            return START_NOT_STICKY;
        }
        new Thread(new Runnable() {
            @Override public void run() {
                final NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
                final long[] last = {0L};
                try {
                    SummaryExport.Result r = ExportJob.runNow(c, o, new ExportJob.Listener() {
                        @Override public void changed(ExportJob.Snap s) {
                            long now = System.currentTimeMillis();
                            if (!s.running || now - last[0] < NOTE_MS) return;
                            last[0] = now;
                            try { nm.notify(ID, build(c, "Making the MG export", "Part " + s.part + " of " + s.parts + ": " + s.what + (s.pct > 0 ? ", " + s.pct + " %" : ""), true, null, null)); } catch (Throwable ignored) { }
                        }
                    });
                    ExportJob.Snap s = ExportJob.snapshot();
                    try { nm.notify(ID_DONE, build(c, s.ok ? "MG export saved" : "MG export FAILED", r == null ? "Export stopped" : r.note, false, s.ok ? s.zipUri : null, s.id)); } catch (Throwable ignored) { }
                } catch (Throwable ignored) {
                } finally {
                    // was: stopForeground(true);      // 0.147.0 FGS (was)
                    // was: stopSelf();      // 0.147.0 FGS (was)
                    end147(c, false);      // 0.147.0 FGS (AUDIT-STABLE E1 risk): only the last job of this service leaves the foreground and stops it
                }
            }
        }, "export-make").start();
        return START_NOT_STICKY;
    }

    // 0.147.0 E1 begin
    static final int ID_ALL147 = 4113, ID_ALL_DONE147 = 4114;
    static final long WAKE_MS147 = 25L * 60L * 1000L;

    /** E1: copy A's export of everything (extra exall_choice) or this copy's part for copy A's request (extra exall_req, B / C, started only by ExportAll.onRequest from the
     *  receiver), in the foreground with a timed partial wake lock (released at the end, at most 25 min). The usual export's path above is unchanged. */
    private int exportAll147(final Context c, final Intent in, final int startId) {
        channel(c);
        final boolean a = in.hasExtra(ExportAll.X_CHOICE);
        final long req = in.getLongExtra(ExportAll.X_REQ, 0L);
        allA147 = a;      // FINAL NIT-4: the hand-over text names this job's kind
        begin147(true, startId);      // FIX-A FGS: this job counts (FINAL RISK-1: before startForeground, with its start id)
        try {
            Notification n = build(c, a ? "Making the MG export of everything" : "Making this copy's files for copy A", a ? "Asking copies B and C, then writing one zip. You can leave the app." : "Copy A asked for this copy's files.", true, null, null);
            if (Build.VERSION.SDK_INT >= 29) startForeground(ID_ALL147, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC); else startForeground(ID_ALL147, n);
            if (a && (ExportAll.running() || ExportJob.snapshot().running)) {      // FIX-A (REVIEW-CODE BUG-1): a second tap, or a usual export running: refused here, the running job keeps the service
                try { ((NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE)).notify(ID_ALL_DONE147, build(c, "MG export of everything not started", ExportAll.running() ? "An export of everything is already being made." : "An export is being made: try again when it is saved.", false, null, null)); } catch (Throwable ignored) { }
                end147(c, true);
                return START_NOT_STICKY;
            }
        } catch (Throwable t) {
            if (!a) ExportAll.reply(c, req, ExportAll.FAILED, "", 0L, "", 0, "no_foreground " + t.getClass().getSimpleName(), 0L);
            else c.getSharedPreferences(ExportAll.PREFS, Context.MODE_PRIVATE).edit().putString("last_line", "Export of everything failed: Android did not let it start (" + t.getClass().getSimpleName() + ")").apply();
            end147(c, true);      // FIX-A FGS: not while the usual export runs in this service (FINAL RISK-1: the count is given back; the stop under the lock with the newest start id)
            return START_NOT_STICKY;
        }
        new Thread(new Runnable() {
            @Override public void run() {
                android.os.PowerManager.WakeLock wl = null;
                try {
                    android.os.PowerManager pm = (android.os.PowerManager) c.getSystemService(Context.POWER_SERVICE);
                    if (pm != null) { wl = pm.newWakeLock(android.os.PowerManager.PARTIAL_WAKE_LOCK, "mgecg:exportall"); wl.setReferenceCounted(false); wl.acquire(WAKE_MS147); }
                } catch (Throwable ignored) { }
                try {
                    if (a) {
                        String line = ExportAll.runA(c, in.getIntExtra(ExportAll.X_CHOICE, 0));
                        boolean ok = line.startsWith("Saved ");
                        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
                        try { nm.notify(ID_ALL_DONE147, build(c, ok ? "MG export of everything saved" : "MG export of everything FAILED", line, false, ok ? ExportAll.lastUri(c) : null, ok ? ExportAll.bare(ExportAll.lastName(c)) : null)); } catch (Throwable ignored) { }
                    } else {
                        ExportAll.serve(c, req, in.getLongExtra(ExportAll.X_T0, 0L), in.getLongExtra(ExportAll.X_T1, 0L), in.getIntExtra(ExportAll.X_DAYS, 1));
                    }
                } catch (Throwable ignored) {
                } finally {
                    try { if (wl != null && wl.isHeld()) wl.release(); } catch (Throwable ignored) { }
                    end147(c, true);      // FIX-A FGS: the foreground goes back to the usual export if it still runs, else the service stops
                }
            }
        }, "export-all").start();
        return START_NOT_STICKY;
    }

    /** E1, copy A: starts the export of everything for choice 0 / 1 / 2 (ExportAll.CHOICES); false when Android refused. */
    static boolean startAll147(Context c, int choice) {
        try {
            Intent i = new Intent(c, ExportService.class).putExtra(ExportAll.X_CHOICE, choice);
            if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i); else c.startService(i);
            return true;
        } catch (Throwable t) { return false; }
    }
    // 0.147.0 E1 end
    // 0.147.0 FGS begin
    /** 0.147.0 (AUDIT-STABLE, E1 risk): the usual export and the export of everything share this service (one instance, one foreground state). Each job counts itself; only the last one
     *  to end leaves the foreground and stops the service, and one that ends while the other runs hands the foreground to the other's notification (4110 / 4113), so neither loses it. */
    private static int usualJobs147, allJobs147;      // FIX-A (REVIEW-CODE BUG-1): static, so a service object made again never loses the count
    private static final Object JOBS147 = new Object();
    /** FINAL (REVIEW-CODE-2 RISK-1): the newest start id this service was given (every onStartCommand path counts its job with it before startForeground). */
    private static int lastStartId147;
    private void begin147(boolean all, int startId) { synchronized (JOBS147) { if (all) allJobs147++; else usualJobs147++; lastStartId147 = startId; } }
    private static int jobs147() { synchronized (JOBS147) { return usualJobs147 + allJobs147; } }
    /** FINAL (REVIEW-CODE-2 RISK-1): the decision, the foreground hand-over and the stop all happen under the lock (a job counted by begin147 waits for it, so a stop decided on 0 jobs
     *  can no longer land under a new job), and the stop is stopSelfResult(the newest start id), so a start Android has queued but not yet delivered keeps the service. */
    private void end147(Context c, boolean all) {
        synchronized (JOBS147) {
            if (all) allJobs147 = Math.max(0, allJobs147 - 1); else usualJobs147 = Math.max(0, usualJobs147 - 1);
            String next = next147(usualJobs147, allJobs147, all);
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (!"stop".equals(next)) {      // FINAL L1 (REVIEW-FINAL): another job runs: hand the foreground over; if that throws, never stop under it (its own end147 stops the service)
                try {
                    if ("usual".equals(next)) { fg147(ID, build(c, "Making the MG export", "Still making the usual export…", true, null, null)); if (all && nm != null) nm.cancel(ID_ALL147); }
                    else { String[] h = handText147(allA147); fg147(ID_ALL147, build(c, h[0], h[1], true, null, null)); if (!all && nm != null) nm.cancel(ID); }      // FINAL NIT-4: copy A's export of everything, or a B / C part for copy A
                } catch (Throwable ignored) { }
                return;
            }
            try { if (all && nm != null) nm.cancel(ID_ALL147); } catch (Throwable ignored) { }
            try { stopForeground(true); } catch (Throwable ignored) { }
            stopSelfResult(lastStartId147);
        }
    }
    /** FINAL (REVIEW-CODE-2 NIT-4): the kind of the export-of-everything job running (true = copy A's own export, false = a copy B / C part for copy A); set at its start. */
    private static volatile boolean allA147 = true;
    /** FINAL NIT-4: the title / text when the foreground goes back to that job: copy A writes the zip, copy B / C makes its files for copy A. Pure. */
    static String[] handText147(boolean a) { return a ? new String[] { "Making the MG export of everything", "Still writing the zip…" } : new String[] { "Making this copy's files for copy A", "Still making this copy's files for copy A…" }; }
    private void fg147(int id, Notification n) { if (Build.VERSION.SDK_INT >= 29) startForeground(id, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC); else startForeground(id, n); }
    /** 0.147.0: after a job ended (endingAll = the export of everything), with usual / all jobs still running: "stop", "usual" (the foreground to 4110) or "all" (to 4113). Pure. */
    static String next147(int usual, int all, boolean endingAll) { return usual + all <= 0 ? "stop" : endingAll ? (usual > 0 ? "usual" : "all") : (all > 0 ? "all" : "usual"); }
    // 0.147.0 FGS end
    static void channel(Context c) {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null && nm.getNotificationChannel(CHANNEL) == null) nm.createNotificationChannel(new NotificationChannel(CHANNEL, "Data export", NotificationManager.IMPORTANCE_LOW));
    }

    /** zipUri / id not null: the 'saved' notification with Send (the share sheet for the zip). */
    static Notification build(Context c, String title, String text, boolean ongoing, String zipUri, String id) {
        Intent open = new Intent(c, HealthActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(c, 0, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(c, CHANNEL) : new Notification.Builder(c);
        b.setSmallIcon(ongoing ? android.R.drawable.stat_sys_upload : android.R.drawable.stat_sys_upload_done).setContentTitle(title).setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(text)).setOngoing(ongoing).setAutoCancel(!ongoing).setOnlyAlertOnce(true).setContentIntent(pi);
        if (zipUri != null) {
            try {
                Uri u = Uri.parse(zipUri);
                Intent send = new Intent(Intent.ACTION_SEND).setType("application/zip").putExtra(Intent.EXTRA_STREAM, u).putExtra(Intent.EXTRA_SUBJECT, id + ".zip")
                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                send.setClipData(ClipData.newRawUri(id + ".zip", u));
                Intent chooser = Intent.createChooser(send, "Send " + id + ".zip").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_GRANT_READ_URI_PERMISSION);
                PendingIntent sp = PendingIntent.getActivity(c, 4112, chooser, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
                b.addAction(android.R.drawable.ic_menu_send, "Send", sp);
            } catch (Throwable ignored) { }
        }
        return b.build();
    }
}
