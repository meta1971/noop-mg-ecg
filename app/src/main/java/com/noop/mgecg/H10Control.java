package com.noop.mgecg;

// FILE VERSION 0.136.0 (12 Dec 2026, H10): NEW. One place to start, stop and read the Polar H10 recorder (PolarH10, in DayLogActivity.java, unchanged) from outside the old
// Day logger screen: the H10 is now the 4th device of every lead run (timing and rhythm anchor, and a 4th lead). Only existing PolarH10 statics are called (start, beginRecording,
// stop, status, lastDataAgeMs, missingPermissions) and read (wanted, recordToFile, readingsOnly, ecgUntilMs); nothing of it is written. The session's length comes from the
// recorder's own log file name (h10_log_<unix s>.txt, opened at START); the current ECG file name from its status text. Copy A only runs the H10 (start in copy B / C is a log line).
// No strap command, no Bluetooth call of its own: PolarH10 does all of that exactly as from the Day logger. NOT RUN ON A DEVICE. Review 136H (F5): stop() is copy A only as well.

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import java.io.File;
import java.util.Locale;

final class H10Control {
    private H10Control() { }

    /** No frame for longer than this = not recording (the recorder's own watchdog restarts the stream at 4 s). */
    static final long FRESH_MS = 5000L;

    /** True while the H10's ECG samples are being written to an h10_ecg file in this copy. */
    static boolean recording(Context c) {
        try {
            if (!PolarH10.wanted || !PolarH10.recordToFile) return false;
            long age = PolarH10.lastDataAgeMs();
            return age >= 0L && age <= FRESH_MS && !ecgPaused(System.currentTimeMillis());
        } catch (Throwable t) { return false; }
    }

    /** One plain line: "H10 recording, 2 min, last frame 0.4 s ago" / "H10 connecting" / "H10 off". */
    static String status(Context c) {
        try {
            boolean w = PolarH10.wanted, rec = PolarH10.recordToFile;
            long now = System.currentTimeMillis();
            long age = w ? PolarH10.lastDataAgeMs() : -1L;
            String st = w ? "" : PolarH10.status();
            long sess = -1L;
            if (!w) forgetSession();
            if (w && rec && age >= 0L && c != null) { long s = sessionStamp(c, now); if (s > 0L) sess = Math.max(0L, now - s * 1000L); }
            return line(w, rec, age, w && ecgPaused(now), sess, st, !CopyB.B);
        } catch (Throwable t) { return "H10 status not known (" + t.getClass().getSimpleName() + ")"; }
    }

    /** Copy A: starts the H10 recording (on the main thread, as the Day logger does); a running preview becomes a recording. Copy B / C: a log line only. */
    static void start(Context c) {
        if (c == null) return;
        Context ac = null; try { ac = c.getApplicationContext(); } catch (Throwable ignored) { }
        final Context app = ac != null ? ac : c;
        if (CopyB.B) { LeadLink.log(app, "H10_CONTROL start ignored copy=" + TriGo.suffix(app.getPackageName()) + " why=the_H10_is_run_by_copy_A"); return; }
        onMain(new Runnable() { @Override public void run() {
            try {
                if (PolarH10.wanted && PolarH10.recordToFile) return;
                if (PolarH10.wanted) { PolarH10.beginRecording(); LeadLink.log(app, "H10_CONTROL preview_to_recording copy=A"); return; }
                String miss = essentialMissing(app);
                if (!miss.isEmpty()) { LeadLink.log(app, "H10_CONTROL start refused copy=A why=permission_missing " + miss); return; }
                PolarH10.start(app);
                LeadLink.log(app, "H10_CONTROL start copy=A");
            } catch (Throwable t) { LeadLink.log(app, "H10_CONTROL start failed " + t); }
        } });
    }

    /** Copy A: stops the H10 recording (the files are closed and kept); nothing happens when it is not running. Copy B / C: a log line only (review 136H, F5: start and stop work only in copy A,
     *  so this never stops a recorder that copy's own Day logger started). */
    static void stop(Context c) {
        Context ac = null; try { ac = c == null ? null : c.getApplicationContext(); } catch (Throwable ignored) { }
        final Context app = ac != null ? ac : c;
        if (CopyB.B) { if (app != null) LeadLink.log(app, "H10_CONTROL stop ignored copy=" + TriGo.suffix(app.getPackageName()) + " why=the_H10_is_run_by_copy_A"); return; }
        onMain(new Runnable() { @Override public void run() {
            try {
                boolean was = PolarH10.wanted;
                PolarH10.stop();
                if (was && app != null) LeadLink.log(app, "H10_CONTROL stop copy=" + TriGo.suffix(app.getPackageName()));
            } catch (Throwable t) { if (app != null) LeadLink.log(app, "H10_CONTROL stop failed " + t); }
        } });
    }

    /** The h10_ecg file being written now ("" when none): the name in the recorder's status text, when that file is in the folder. */
    static String file(Context c) {
        try {
            if (!recording(c)) return "";
            String n = fileOf(PolarH10.status());
            if (n.isEmpty()) return "";
            File d = c.getExternalFilesDir(null);
            return d != null && new File(d, n).isFile() ? n : "";
        } catch (Throwable t) { return ""; }
    }

    /** The Bluetooth permissions the recorder needs that are missing ("" = none); the notification permission is not needed to record (as the Day logger treats it). */
    static String essentialMissing(Context c) {
        StringBuilder sb = new StringBuilder();
        try { for (String p : PolarH10.missingPermissions(c)) if (!"android.permission.POST_NOTIFICATIONS".equals(p)) sb.append(sb.length() == 0 ? "" : ",").append(p.substring(p.lastIndexOf('.') + 1)); }
        catch (Throwable t) { return ""; }
        return sb.toString();
    }

    private static boolean ecgPaused(long now) { return PolarH10.readingsOnly && now > PolarH10.ecgUntilMs; }

    private static void onMain(Runnable r) {
        if (Looper.myLooper() == Looper.getMainLooper()) r.run(); else new Handler(Looper.getMainLooper()).post(r);
    }

    // ------------------------------------------------------------------ the session's start (newest h10_log file), looked up at most every 30 s; never listed on the main thread
    private static final Object LOCK = new Object();
    private static long sessStamp = -1L, sessLookMs = 0L; private static boolean sessFor; private static volatile boolean sessBusy;
    private static void forgetSession() { synchronized (LOCK) { sessFor = false; sessStamp = -1L; } }
    /** The cached stamp; when it is older than 30 s it is looked up again (on the main thread: on a thread of its own, the line shows no length until it is in). */
    private static long sessionStamp(Context c, long now) {
        synchronized (LOCK) { if (sessFor && now - sessLookMs < 30000L) return sessStamp; }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            if (!sessBusy) {
                sessBusy = true;
                Context ac = null; try { ac = c.getApplicationContext(); } catch (Throwable ignored) { }
                final Context app = ac != null ? ac : c;
                try { new Thread(new Runnable() { @Override public void run() { try { lookup(app, System.currentTimeMillis()); } finally { sessBusy = false; } } }, "h10-session").start(); }
                catch (Throwable t) { sessBusy = false; }
            }
            synchronized (LOCK) { return sessStamp; }
        }
        return lookup(c, now);
    }
    private static long lookup(Context c, long now) {
        long s;
        try { File d = c.getExternalFilesDir(null); s = d == null ? -1L : sessionStampOf(d.list(), now); } catch (Throwable t) { s = -1L; }
        synchronized (LOCK) { sessStamp = s; sessFor = true; sessLookMs = now; }
        return s;
    }

    // ------------------------------------------------------------------ pure parts (no Android; tested off the phone)
    /** The status line from the recorder's state. age = ms since the last frame (-1 = not streaming); ecgPaused = 'ECG only during readings' and no reading now; sessionMs = since START (-1 = not known). */
    static String line(boolean wanted, boolean record, long age, boolean ecgPaused, long sessionMs, String stateText, boolean copyA) {
        if (!wanted) {
            String s = stateText == null ? "" : stateText;
            if (s.startsWith("STOPPED: ")) return "H10 off (stopped: " + clip(firstLine(s.substring(9)), 90) + ")";
            return copyA ? "H10 off" : "H10 off (the H10 is run by copy A)";
        }
        if (!record) return "H10 preview only (nothing is saved)";
        if (age < 0L) return "H10 connecting";
        if (age > FRESH_MS) return "H10 no data for " + (age / 1000L) + " s, reconnecting";
        if (ecgPaused) return "H10 connected, heart rate only (ECG files only during readings)";
        return "H10 recording" + (sessionMs >= 0L ? ", " + dur(sessionMs) : "") + String.format(Locale.UK, ", last frame %.1f s ago", age / 1000.0);
    }

    static String dur(long ms) {
        long s = ms / 1000L;
        if (s < 60L) return s + " s";
        long m = s / 60L;
        if (m < 120L) return m + " min";
        return String.format(Locale.UK, "%d h %02d min", m / 60L, m % 60L);
    }

    /** The file name on the "file h10_ecg_<s>.csv" line of the recorder's status text ("" when none). */
    static String fileOf(String statusText) {
        if (statusText == null) return "";
        for (String l : statusText.split("\n")) { if (l.startsWith("file ")) { String n = l.substring(5).trim(); return H10Slice.stamp(n) >= 0L ? n : ""; } }
        return "";
    }

    /** The newest h10_log_<s>.txt second that is not in the future (-1 when none). */
    static long sessionStampOf(String[] names, long nowMs) {
        long best = -1L;
        if (names == null) return best;
        for (String n : names) {
            if (n == null || !n.startsWith("h10_log_") || !n.endsWith(".txt")) continue;
            try { long s = Long.parseLong(n.substring(8, n.length() - 4)); if (s * 1000L <= nowMs + 5000L && s > best) best = s; } catch (NumberFormatException ignored) { }
        }
        return best;
    }

    private static String firstLine(String s) { int k = s.indexOf('\n'); return k < 0 ? s : s.substring(0, k); }
    private static String clip(String s, int n) { return s.length() <= n ? s : s.substring(0, n - 1) + "…"; }
}
