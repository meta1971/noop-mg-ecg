package com.noop.mgecg;

// FILE VERSION 0.146.0 (18 Dec 2026): (CATCH, GTEST) two more exact alarms beside the 15-minute one (7101, unchanged): request code 7102 action SPO2_CATCH (the next SpO2 window job: catch, slot-rule test or two-hour report capture; MainActivity.spo2CatchAlarm) and 7103 action GTEST_TICK (a guided test's next step: GuidedTest.tick through MainActivity.gtestAlarm), each one at a time (a new time replaces the pending one), both dispatched by LoggerAlarmReceiver before its 15-minute work. setExactAndAllowWhileIdle when exact alarms are allowed (SCHEDULE_EXACT_ALARM, held since 0.19.0), else setAndAllowWhileIdle. No manifest change. Copy H: never.
// FILE VERSION 0.19.0 (27 Oct 2026): an alarm every 15 minutes that brings the logger back if Android ended the process (it cannot help after a force stop).

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

final class LoggerAlarm {
    private LoggerAlarm() {}

    static final long EVERY_MS = 15L * 60L * 1000L;

    static void schedule(Context c) { scheduleIn(c, EVERY_MS); }

    /** One alarm at a time (same PendingIntent): a quick one after the app was swiped away, the regular one otherwise. */
    static void scheduleIn(Context c, long ms) {
        try {
            if (!DayLog.enabled(c)) return;
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            if (am == null) return;
            PendingIntent pi = PendingIntent.getBroadcast(c, 7101, new Intent(c, LoggerAlarmReceiver.class), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            long at = System.currentTimeMillis() + ms;
            if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
            else am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
            c.getSharedPreferences("linkdiag", Context.MODE_PRIVATE).edit().putLong("alarm_next_ms", at).apply();       // 0.19.4: shown on Strap data, so a late or missing alarm is visible
        } catch (Throwable ignored) { }
    }
    // 0.146.0 CATCH begin
    static final int CATCH_CODE = 7102, GTEST_CODE = 7103;
    static final String ACTION_CATCH = "SPO2_CATCH", ACTION_GTEST = "GTEST_TICK";

    private static PendingIntent pending(Context c, int code, String action) {
        return PendingIntent.getBroadcast(c, code, new Intent(c, LoggerAlarmReceiver.class).setAction(action), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    /** One exact alarm at phone time atMs (replaces the pending one of the same code). False when not set (copy H, no alarm service). */
    private static boolean exactAt(Context c, int code, String action, long atMs) {
        try {
            if (BuildConfig.COPY_H) return false;
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            if (am == null) return false;
            PendingIntent pi = pending(c, code, action);
            if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMs, pi);
            else am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMs, pi);
            return true;
        } catch (Throwable t) { return false; }
    }

    private static void cancel(Context c, int code, String action) {
        try { AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE); if (am != null) am.cancel(pending(c, code, action)); } catch (Throwable ignored) { }
    }

    /** The SpO2 window job alarm (A1 / A5 / B4), only while the day logger holds the strap link. */
    static boolean scheduleCatch(Context c, long atMs) { return DayLog.enabled(c) && exactAt(c, CATCH_CODE, ACTION_CATCH, atMs); }
    static void cancelCatch(Context c) { cancel(c, CATCH_CODE, ACTION_CATCH); }

    /** A guided test's next step (GuidedTest.Hooks.scheduleAt). */
    static boolean scheduleGtest(Context c, long atMs) { return exactAt(c, GTEST_CODE, ACTION_GTEST, atMs); }
    static void cancelGtest(Context c) { cancel(c, GTEST_CODE, ACTION_GTEST); }

    /** True when exact alarms are allowed (else the window jobs may come late and a late catch is skipped). */
    static boolean exactAllowed(Context c) {
        try { AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE); return am != null && (Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()); } catch (Throwable t) { return false; }
    }
    // 0.146.0 CATCH end
}
