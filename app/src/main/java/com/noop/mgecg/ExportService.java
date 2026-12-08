package com.noop.mgecg;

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
        final Context c = getApplicationContext();
        final SummaryExport.Options o = new SummaryExport.Options();
        if (in != null) { o.days = in.getIntExtra("days", 1); o.raw = in.getBooleanExtra("raw", false); o.analysis = in.getBooleanExtra("analysis", false); }
        channel(c);
        try {
            Notification n = build(c, "Making the MG export", "Starting…", true, null, null);
            if (Build.VERSION.SDK_INT >= 29) startForeground(ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC); else startForeground(ID, n);
        } catch (Throwable t) {
            new Thread(new Runnable() { @Override public void run() { ExportJob.runNow(c, o, null); } }, "export-make").start();      // runs without the notification
            stopSelf();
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
                    stopForeground(true);
                    stopSelf();
                }
            }
        }, "export-make").start();
        return START_NOT_STICKY;
    }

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
