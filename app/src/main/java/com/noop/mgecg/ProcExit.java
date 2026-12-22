package com.noop.mgecg;

// FILE VERSION 0.149.0 (21 Dec 2026): (X) X2b (STABLE21 P2): every exit check() finds is also kept as not yet logged (prefs procexit, pending149, newest 24) and logged once as a PROCESS_EXIT line: at once when a log file is open in this process (MainActivity.logReady149), else by the next screen start (takePending149). The service start and the 15-min alarm read the history first, so before 0.149.0 the screen found nothing new (0 PROCESS_EXIT lines in the week of 14-21 Dec, 16 exits counted).
// FILE VERSION 0.113.0 (5 Dec 2026): check() also saves the system's ANR / native-crash trace of each such exit (AnrTrace.saveExitTraces, before the seen_ts filter, off the main thread),
//   is synchronized (two callers at one process start could store a line twice), and a USER_REQUESTED exit whose description says installPackageLI is labelled
//   "app update installed" (WebView update when the description names WebView) instead of "swiped away or force stopped in settings".
// FILE VERSION 0.19.0 (27 Oct 2026): why did Android end the app process? Reads the system's own exit history (API 30 and up) and keeps the newest lines.

import android.app.ActivityManager;
import android.app.ApplicationExitInfo;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * On the night of 26 to 27 Oct the app process ended silently at 00:06:48 (the strap logged BLE_CONNECTION_DOWN two seconds after the last log line, and
 * the log is empty until the screen was opened at 05:56). An app cannot log its own death, but Android keeps the reason: this class reads it at the next
 * start and from the logger alarm, and keeps the newest lines in preferences for the Strap data screen and the log.
 */
final class ProcExit {
    private ProcExit() {}

    static String reasonName(int r) {
        switch (r) {
            case ApplicationExitInfo.REASON_UNKNOWN: return "UNKNOWN";
            case ApplicationExitInfo.REASON_EXIT_SELF: return "EXIT_SELF (the app ended itself)";
            case ApplicationExitInfo.REASON_SIGNALED: return "SIGNALED (killed by a signal, usually 9)";
            case ApplicationExitInfo.REASON_LOW_MEMORY: return "LOW_MEMORY";
            case ApplicationExitInfo.REASON_CRASH: return "CRASH (uncaught exception)";
            case ApplicationExitInfo.REASON_CRASH_NATIVE: return "CRASH_NATIVE";
            case ApplicationExitInfo.REASON_ANR: return "ANR (not responding)";
            case ApplicationExitInfo.REASON_INITIALIZATION_FAILURE: return "INITIALIZATION_FAILURE";
            case ApplicationExitInfo.REASON_PERMISSION_CHANGE: return "PERMISSION_CHANGE";
            case ApplicationExitInfo.REASON_EXCESSIVE_RESOURCE_USAGE: return "EXCESSIVE_RESOURCE_USAGE";
            case ApplicationExitInfo.REASON_USER_REQUESTED: return "USER_REQUESTED (swiped away or force stopped in settings)";
            case ApplicationExitInfo.REASON_USER_STOPPED: return "USER_STOPPED (the user or a profile was stopped)";
            case ApplicationExitInfo.REASON_DEPENDENCY_DIED: return "DEPENDENCY_DIED";
            case ApplicationExitInfo.REASON_OTHER: return "OTHER (a system or vendor kill)";
            case ApplicationExitInfo.REASON_FREEZER: return "FREEZER";
            case ApplicationExitInfo.REASON_PACKAGE_STATE_CHANGE: return "PACKAGE_STATE_CHANGE";
            case ApplicationExitInfo.REASON_PACKAGE_UPDATED: return "PACKAGE_UPDATED (an update was installed)";
            default: return "reason " + r;
        }
    }

    static String importanceName(int i) {
        if (i <= 100) return "foreground";
        if (i <= 125) return "foreground service";
        if (i <= 200) return "visible";
        if (i <= 300) return "service";
        if (i <= 400) return "cached";
        return "gone (" + i + ")";
    }

    /** 0.113.0: the reason text of one exit. A USER_REQUESTED exit whose description says installPackageLI ("stop com.noop.mgecg due to installPackageLI")
     *  was an update being installed, not a swipe or a force stop. Pure. */
    static String reasonText(int reason, String description) {
        if (reason == ApplicationExitInfo.REASON_USER_REQUESTED && description != null && description.contains("installPackageLI"))
            return description.toLowerCase(Locale.UK).contains("webview") ? "USER_REQUESTED (WebView update installed)" : "USER_REQUESTED (app update installed)";
        return reasonName(reason);
    }

    /** Lines for exits not seen before (newest first), already stored for the Strap data screen. Empty below Android 11 or when nothing is new. */
    static synchronized List<String> check(Context c) {
        List<String> fresh = new ArrayList<>();
        if (Build.VERSION.SDK_INT < 30) return fresh;
        try {
            ActivityManager am = (ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE);
            if (am == null) return fresh;
            List<ApplicationExitInfo> l = am.getHistoricalProcessExitReasons(c.getPackageName(), 0, 12);
            try { AnrTrace.saveExitTraces(c); } catch (Throwable ignored) { }      // 0.113.0: every kept ANR / native crash, saved once by its own name (not by seen_ts); its own read of the whole history
            SharedPreferences p = c.getSharedPreferences("procexit", Context.MODE_PRIVATE);
            long seen = p.getLong("seen_ts", 0L), maxTs = seen;
            SimpleDateFormat f = new SimpleDateFormat("EEE d MMM HH:mm:ss", Locale.UK);
            for (ApplicationExitInfo e : l) {
                long ts = e.getTimestamp();
                if (ts <= seen) continue;
                if (ts > maxTs) maxTs = ts;
                String d = e.getDescription();
                String why = reasonText(e.getReason(), d);      // 0.113.0
                if (d != null && d.length() > 110) d = d.substring(0, 110);
                fresh.add(f.format(new Date(ts)) + "  " + why + ", was " + importanceName(e.getImportance()) + ", process " + e.getProcessName()
                        + (e.getStatus() != 0 ? ", status " + e.getStatus() : "") + (d != null && !d.isEmpty() ? ", " + d : ""));
            }
            if (!fresh.isEmpty()) {
                String old = p.getString("lines", "");
                StringBuilder s = new StringBuilder();
                for (String x : fresh) s.append(x).append('\n');
                String[] o = old.isEmpty() ? new String[0] : old.split("\n");
                for (int i = 0; i < o.length && i < 8 - fresh.size(); i++) s.append(o[i]).append('\n');
                p.edit().putLong("seen_ts", maxTs).putString("lines", s.toString().trim()).apply();
                p.edit().putString(PENDING149, addPending149(p.getString(PENDING149, ""), fresh, PENDING_MAX149)).apply();      // 0.149.0 X: X2b: kept until logged once
            }
        } catch (Throwable ignored) { }
        try { if (MainActivity.logReady149()) for (String x : takePending149(c)) MainActivity.appLog("PROCESS_EXIT " + x); } catch (Throwable ignored) { }      // 0.149.0 X: X2b: logged now when a log file is open here (service / alarm with the headless link)
        return fresh;
    }
    // 0.149.0 X begin
    /** 0.149.0 (X2b): the preference that holds the exit lines not logged yet (newest first, one per line), and how many it keeps. */
    static final String PENDING149 = "pending149";
    static final int PENDING_MAX149 = 24;
    /** Pure: the fresh lines (newest first) put before the old pending ones, a line already held not added twice, at most max lines (the oldest dropped). */
    static String addPending149(String old, List<String> fresh, int max) {
        java.util.LinkedHashSet<String> s = new java.util.LinkedHashSet<>();
        if (fresh != null) for (String x : fresh) if (x != null && !x.isEmpty()) s.add(x.replace('\n', ' '));
        if (old != null && !old.isEmpty()) for (String x : old.split("\n")) if (!x.isEmpty()) s.add(x);
        StringBuilder b = new StringBuilder(); int k = 0;
        for (String x : s) { if (k++ >= max) break; if (b.length() > 0) b.append('\n'); b.append(x); }
        return b.toString();
    }
    /** Pure: the held lines oldest first (the order they are logged in). */
    static List<String> pendingOldestFirst149(String held) {
        List<String> o = new ArrayList<>();
        if (held == null || held.isEmpty()) return o;
        String[] a = held.split("\n"); for (int i = a.length - 1; i >= 0; i--) if (!a[i].isEmpty()) o.add(a[i]);
        return o;
    }
    /** The exits not logged yet, oldest first, and forgets them (so each is logged once). Same lock as check(). Never throws. */
    static synchronized List<String> takePending149(Context c) {
        try {
            SharedPreferences p = c.getSharedPreferences("procexit", Context.MODE_PRIVATE);
            List<String> o = pendingOldestFirst149(p.getString(PENDING149, ""));
            if (!o.isEmpty()) p.edit().remove(PENDING149).apply();
            return o;
        } catch (Throwable t) { return new ArrayList<>(); }
    }
    // 0.149.0 X end

    /** The stored lines, newest first. */
    static String stored(Context c) {
        try { return c.getSharedPreferences("procexit", Context.MODE_PRIVATE).getString("lines", ""); } catch (Throwable t) { return ""; }
    }
}
