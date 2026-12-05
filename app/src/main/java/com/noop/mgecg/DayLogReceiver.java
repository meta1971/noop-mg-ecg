package com.noop.mgecg;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;

import java.util.concurrent.atomic.AtomicBoolean;

/** Handles the two notification buttons. */
public class DayLogReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        final String a = i == null ? null : i.getAction();
        if (DayLogService.ACTION_MARK.equals(a)) {
            // 0.113.0: the insert waited for the database on the main thread; now the time is taken here and the insert runs on the daylog-bg thread,
            // with the broadcast kept open (goAsync) until it is written
            final Context app = c.getApplicationContext();
            final long ms = System.currentTimeMillis();
            final Runnable fin = finisher(goAsync());
            DayLog.bg(new Runnable() { @Override public void run() {
                try { DayLog.addEventAt(app, ms, "marker", "from notification"); } finally { fin.run(); }
            } });
            DayLogService.refresh(c);
        } else if (DayLogService.ACTION_PULL.equals(a)) {
            MainActivity.requestPull();
        } else if (EcgReminder.isAction(a)) {          // 0.42.0: reading reminders and their snooze
            EcgReminder.onAction(c, a);
        } else if (WellbeingReminder.isAction(a)) {          // 0.60.0: the wind-down reminder tied to the bed plan
            WellbeingReminder.onAction(c, a);
        } else if (IntakeNotifier.kindOf(a) != null) {          // 0.38.0: Drink, Carb meal, Caffeine from the intake notification
            final Context app = c.getApplicationContext();      // 0.113.0: insert and notification text on the daylog-bg thread, as above
            final long ms = System.currentTimeMillis();
            final Runnable fin = finisher(goAsync());
            DayLog.bg(new Runnable() { @Override public void run() {
                try { IntakeNotifier.onAction(app, a, ms); } finally { fin.run(); }
            } });
        }
    }

    /** 0.113.0: finishes the broadcast once: when the job is done, or after 8 s at the latest (a broadcast still open after 10 s is itself reported as
     *  not responding; a job that waits longer for the database still runs to the end). */
    private static Runnable finisher(final PendingResult pr) {
        final AtomicBoolean done = new AtomicBoolean(false);
        final Runnable f = new Runnable() { @Override public void run() {
            if (pr != null && done.compareAndSet(false, true)) { try { pr.finish(); } catch (Throwable ignored) { } }
        } };
        try { new Handler(Looper.getMainLooper()).postDelayed(f, 8000L); } catch (Throwable ignored) { }
        return f;
    }
}
