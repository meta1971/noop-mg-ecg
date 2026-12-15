package com.noop.mgecg;

// FILE VERSION 0.140.0 (15 Dec 2026): each run also leaves a 'LOGGER_ALARM ...' line in the app log (LoggerWatch decides: every run that finds the service restarted, no strap link loop,
//   a late alarm or a good link without pulls; otherwise once an hour), held in preferences (loggerwatch / held) while no screen holds the link loop and written by the next run that has
//   one. 14 Dec: copies B and C were silent 16:34-20:48 with nothing in their export to say why. It also asks MainActivity to stop a timed raw motion capture that is past its time
//   (rawCaptureAlarm; nothing when none runs). Everything else as before, in the same order.
// FILE VERSION 0.19.0 (27 Oct 2026)

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

/** Every 15 minutes: note that the alarm ran, read why the process last ended, start the logger service if it is not running, check for stale data, arm the next alarm. */
public class LoggerAlarmReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        final PendingResult pr = goAsync();
        final Context app = c.getApplicationContext();
        new Thread(new Runnable() {
            @Override public void run() {
                try {
                    LoggerAlarm.schedule(app);          // 0.19.4: arm the NEXT alarm first, so nothing below can break the chain (the 10:40 alarm on 27 Oct never came)
                    DayLogService.bump(app, "alarm");
                    app.getSharedPreferences("linkdiag", Context.MODE_PRIVATE).edit().putLong("alarm_ms", System.currentTimeMillis()).putBoolean("alarm_alive", DayLogService.alive).apply();
                    ProcExit.check(app);
                    if (DayLog.enabled(app)) {
                        watch(app);                     // 0.140.0: before the restart below, so it sees whether the service was running
                        if (!DayLogService.alive) { DayLogService.bump(app, "alarm_restart"); DayLogService.start(app); }
                        else DayLogService.tryHost(app);
                        KeepAlive.checkStale(app);
                        MainActivity.rawCaptureAlarm(app);      // 0.140.0: a timed raw motion capture past its time is stopped on the screen that holds the strap link
                    }
                } catch (Throwable ignored) {
                } finally {
                    pr.finish();
                }
            }
        }, "logger-alarm").start();
    }

    /** 0.140.0: the LOGGER_ALARM line (LoggerWatch). Held lines go out first, as soon as a screen holds the link loop. Never throws. */
    static void watch(Context app) {
        try {
            long now = System.currentTimeMillis();
            SharedPreferences w = app.getSharedPreferences("loggerwatch", Context.MODE_PRIVATE);
            long prev = w.getLong("prev_ms", 0L), lastPull = DayLog.lastPullMs(app);
            boolean alive = DayLogService.alive, loop = MainActivity.linkRunning(), good = false;
            String chip = "";
            try { LinkState.Info li = MainActivity.linkState(app); good = li.level == LinkState.GOOD; chip = li.chip; } catch (Throwable ignored) { }
            boolean overlay = true;
            try { overlay = android.os.Build.VERSION.SDK_INT < 23 || android.provider.Settings.canDrawOverlays(app); } catch (Throwable ignored) { }
            String v = LoggerWatch.verdict(alive, loop, good, now, lastPull, DayLog.intervalMin(app), prev);
            String held = w.getString("held", "");
            SharedPreferences.Editor e = w.edit().putLong("prev_ms", now);
            if (loop && !held.isEmpty()) { for (String h : LoggerWatch.lines(held)) MainActivity.appLog(h); held = ""; e.putString("held", ""); }
            if (LoggerWatch.shouldLog(v, now, w.getLong("log_ms", 0L))) {
                String line = LoggerWatch.line(v, alive, loop, chip, now, lastPull, prev, overlay);
                if (loop) MainActivity.appLog(line);
                else { e.putString("held", LoggerWatch.hold(held, new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.UK).format(new java.util.Date(now)), line)); android.util.Log.i("MG_APP", line); }
                e.putLong("log_ms", now);
            }
            e.apply();
        } catch (Throwable ignored) { }
    }
}
