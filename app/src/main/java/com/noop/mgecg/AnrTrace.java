package com.noop.mgecg;

// FILE VERSION 0.113.0 (5 Dec 2026): NEW. ANR evidence that survives (ANR audit 5 Dec 16:50: no trace was kept, so no suspect could be proven).
//   (a) saveExitTraces: the system's own trace of every ANR / native-crash exit (API 30+, ApplicationExitInfo.getTraceInputStream) copied once to
//       filesDir/anr/anr_trace_<yyyyMMdd_HHmmss>_<pid>.txt (512 KB cap each, newest 5 kept); called from ProcExit.check, off the main thread.
//   (b) a main-thread watchdog (main process only, once per process): a no-op is posted to the main looper every 1 s; one not run after 4 s writes
//       filesDir/anr/stall_<yyyyMMdd_HHmmss>.txt with the main thread's stack and every live app thread's stack (newest 10 kept), log MAIN_STALL.
//       This also catches an ANR answered with "Wait" (Android keeps no exit record for it).
//   (c) summaryLines: up to 6 short lines about the saved files, for the Strap data page.
//   (d) pullMembers / manifestLine: the files of the last 7 days for the Full pull (ReadingPull.make).
// Nothing here touches BLE, the strap, the database or any saving format.

import android.app.ActivityManager;
import android.app.ApplicationExitInfo;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

final class AnrTrace {
    private AnrTrace() {}

    static final String DIR = "anr";
    static final String TRACE_PREFIX = "anr_trace_", STALL_PREFIX = "stall_";
    static final long TRACE_CAP = 512L * 1024L;
    static final int KEEP_TRACES = 5, KEEP_STALLS = 10, MAX_SUMMARY = 6;
    static final long POST_MS = 1000L, STALL_MS = 4000L, PULL_DAYS_MS = 7L * 86400000L;
    static final int STALL_BODY_CAP = 480000;      // review: characters of stacks kept in a stall file (pullMembers skips files over TRACE_CAP + 4096 bytes)
    private static final String PREFS = "anrtrace";

    static File dir(Context c) { return new File(c.getFilesDir(), DIR); }

    private static String stamp(long ms) { return new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.UK).format(new Date(ms)); }

    /** anr_trace_<yyyyMMdd_HHmmss>_<pid>.txt for an exit at ms (phone time). Pure. */
    static String traceName(long ms, int pid) { return TRACE_PREFIX + stamp(ms) + "_" + pid + ".txt"; }

    private static void log(String s) { try { MainActivity.appLog(s); } catch (Throwable ignored) { } }      // app log + Android log

    // ------------------------------------------------------------------ (a) traces of ANR and native-crash exits
    /** Reads this package's whole kept exit history (maxNum 0 = all: ProcExit reads only the newest 12, and the report viewer's exits can push an ANR out of
     *  those) and saves the trace of every ANR / native crash not saved before. API 30+. A call on the main thread moves itself to a short-lived thread. Never throws. */
    static void saveExitTraces(final Context c) {
        if (Build.VERSION.SDK_INT < 30 || c == null) return;
        try {
            if (Looper.myLooper() == Looper.getMainLooper()) {
                new Thread(new Runnable() { @Override public void run() { saveExitTraces(c); } }, "anr-trace-save").start();
                return;
            }
            ActivityManager am = (ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE);
            if (am != null) saveExitTraces(c, am.getHistoricalProcessExitReasons(c.getPackageName(), 0, 0));
        } catch (Throwable ignored) { }
    }

    /** As saveExitTraces(c) with an exit list already read. A call on the main thread moves itself to a short-lived thread. Never throws. */
    static void saveExitTraces(final Context c, final List<ApplicationExitInfo> l) {
        if (Build.VERSION.SDK_INT < 30 || c == null || l == null || l.isEmpty()) return;
        try {
            if (Looper.myLooper() == Looper.getMainLooper()) {
                new Thread(new Runnable() { @Override public void run() { saveExitTraces(c, l); } }, "anr-trace-save").start();
                return;
            }
        } catch (Throwable ignored) { }
        synchronized (AnrTrace.class) {
            try {
                File d = dir(c);
                SharedPreferences p = c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
                String done0 = p.getString("saved", "|"), done = done0;
                for (ApplicationExitInfo e : l) {
                    int r = e.getReason();
                    if (r != ApplicationExitInfo.REASON_ANR && r != ApplicationExitInfo.REASON_CRASH_NATIVE) continue;
                    long ts = e.getTimestamp();
                    String key = ts + "_" + e.getPid();
                    if (done.contains("|" + key + "|")) continue;                      // saved before, also when it has since been rotated out
                    String name = traceName(ts, e.getPid());
                    File f = new File(d, name);
                    if (f.exists()) { done = remember(done, key); continue; }
                    InputStream in = null;
                    try { in = e.getTraceInputStream(); } catch (Throwable ignored) { }
                    if (in == null) continue;                                          // no trace kept by the system for this one
                    if (!d.isDirectory()) d.mkdirs();
                    long n;
                    try { n = copyCapped(in, f, TRACE_CAP, r == ApplicationExitInfo.REASON_ANR); }
                    catch (Throwable t) { try { f.delete(); } catch (Throwable ignored) { } continue; }          // tried again next time
                    finally { try { in.close(); } catch (Throwable ignored) { } }
                    try { f.setLastModified(ts); } catch (Throwable ignored) { }      // the exit's time, for the 7-day Full pull window
                    String desc = e.getDescription(); if (desc == null) desc = ""; if (desc.length() > 120) desc = desc.substring(0, 120);
                    String kind = r == ApplicationExitInfo.REASON_ANR ? "ANR" : "native crash";
                    p.edit().putString("m_" + name, kind + "|" + e.getProcessName() + "|" + desc.replace('|', '/').replace('\n', ' ')).apply();
                    done = remember(done, key);
                    log("ANR_TRACE_SAVED " + name + " " + kind + " bytes=" + n + " process=" + e.getProcessName());
                }
                if (!done.equals(done0)) p.edit().putString("saved", done).apply();
                for (File gone : rotate(d, TRACE_PREFIX, KEEP_TRACES)) p.edit().remove("m_" + gone.getName()).apply();
            } catch (Throwable ignored) { }
        }
    }

    /** "|k1|k2|...|" with key added, the newest 40 kept. Pure. */
    static String remember(String done, String key) {
        List<String> ks = new ArrayList<>();
        for (String k : (done == null ? "" : done).split("\\|")) if (!k.isEmpty()) ks.add(k);
        if (!ks.contains(key)) ks.add(key);
        while (ks.size() > 40) ks.remove(0);
        StringBuilder s = new StringBuilder("|");
        for (String k : ks) s.append(k).append('|');
        return s.toString();
    }

    /** Copies at most cap bytes of in to f; returns the bytes copied. A text trace cut at the cap ends with a note line. Pure Java. */
    static long copyCapped(InputStream in, File f, long cap, boolean text) throws java.io.IOException {
        long tot = 0; boolean cut = false;
        try (OutputStream os = new FileOutputStream(f)) {
            byte[] b = new byte[8192]; int n;
            while ((n = in.read(b)) > 0) {
                int k = (int) Math.min(n, cap - tot);
                if (k > 0) { os.write(b, 0, k); tot += k; }
                if (tot >= cap) { cut = k < n || in.read() >= 0; break; }
            }
            if (cut && text) os.write(("\n[cut at " + (cap / 1024) + " KB by MG Heart]\n").getBytes("UTF-8"));
        }
        return tot;
    }

    /** Keeps the newest keep files of dir whose name starts with prefix and ends with .txt (newest = largest name: the names carry yyyyMMdd_HHmmss); deletes
     *  the rest and returns them. Pure Java. */
    static List<File> rotate(File dir, String prefix, int keep) {
        List<File> gone = new ArrayList<>();
        File[] fs = dir == null ? null : dir.listFiles();
        if (fs == null) return gone;
        List<File> mine = new ArrayList<>();
        for (File f : fs) if (f.isFile() && f.getName().startsWith(prefix) && f.getName().endsWith(".txt")) mine.add(f);
        File[] a = mine.toArray(new File[0]);
        Arrays.sort(a, new java.util.Comparator<File>() { @Override public int compare(File x, File y) { return y.getName().compareTo(x.getName()); } });
        for (int i = keep; i < a.length; i++) if (a[i].delete()) gone.add(a[i]);
        return gone;
    }

    // ------------------------------------------------------------------ (b) main-thread watchdog
    /** The watchdog's timing, kept apart from Android so it can be tested off the phone. step() is called every POST_MS by the watchdog thread. */
    static final class Monitor {
        interface Sink {
            long now();                                   // a clock that stops in deep sleep (uptime), so a phone asleep is not a stall
            void post(Runnable r);                        // to the main looper
            void stallStarted(long postedAt, long soFarMs);
            void stallGrew(long postedAt, long soFarMs);  // the stall went on to twice its last noted length (8 s, 16 s, ...): the file says so
            void stallEnded(long postedAt, long totalMs);
        }
        private final Sink sink;
        private final long stallMs;
        private long seq = 0, postedAt = -1, noted = 0, lastStep = -1;
        private volatile long ranSeq = 0, ranAt = 0;
        private boolean inStall = false;
        /** review: a gap this long between two steps means the watchdog thread itself did not run (the whole process was paused: cached-app freezer, SIGSTOP). */
        static final long PAUSE_MS = 3000L;
        Monitor(Sink sink, long stallMs) { this.sink = sink; this.stallMs = stallMs; }

        boolean inStall() { return inStall; }

        void step() {
            long now = sink.now();
            long gap = lastStep < 0 ? 0L : now - lastStep;
            lastStep = now;
            if (postedAt < 0) { post(now); return; }
            if (ranSeq == seq) {                                          // the last no-op ran
                if (inStall) { inStall = false; sink.stallEnded(postedAt, Math.max(0L, ranAt - postedAt)); }
                post(now);
                return;
            }
            if (!inStall && gap > PAUSE_MS) { postedAt = now; return; }  // review: the pause stopped both threads; measure the queued no-op from now
            long waited = now - postedAt;
            if (!inStall) {
                if (waited >= stallMs) { inStall = true; noted = waited; sink.stallStarted(postedAt, waited); }
            } else if (waited >= 2 * noted) { noted = waited; sink.stallGrew(postedAt, waited); }
        }

        private void post(long now) {
            final long s = ++seq;
            postedAt = now;
            sink.post(new Runnable() { @Override public void run() { ranAt = sink.now(); ranSeq = s; } });
        }
    }

    private static final AtomicBoolean started = new AtomicBoolean(false);

    /** 0.113.0: name of this process (null when it cannot be read). */
    static String processName() {
        try { if (Build.VERSION.SDK_INT >= 28) return android.app.Application.getProcessName(); } catch (Throwable ignored) { }
        try (BufferedReader r = new BufferedReader(new FileReader("/proc/self/cmdline"))) {
            String s = r.readLine(); if (s == null) return null;
            int z = s.indexOf('\0'); return (z >= 0 ? s.substring(0, z) : s).trim();
        } catch (Throwable ignored) { return null; }
    }

    /** Starts the watchdog once per process, in the main process only (not :report). Any thread. Never throws. */
    static void startWatchdog(Context c) {
        try {
            if (started.get() || c == null) return;
            final Context app = c.getApplicationContext();
            String pn = processName();
            if (pn != null && !pn.equals(app.getPackageName())) return;
            if (!started.compareAndSet(false, true)) return;
            final Handler main = new Handler(Looper.getMainLooper());
            final StallWriter w = new StallWriter(app);
            final Monitor m = new Monitor(new Monitor.Sink() {
                @Override public long now() { return SystemClock.uptimeMillis(); }
                @Override public void post(Runnable r) { main.post(r); }
                @Override public void stallStarted(long postedAt, long soFarMs) { w.started(postedAt, soFarMs); }
                @Override public void stallGrew(long postedAt, long soFarMs) { w.update(soFarMs, false); }
                @Override public void stallEnded(long postedAt, long totalMs) { w.update(totalMs, true); }
            }, STALL_MS);
            Thread t = new Thread(new Runnable() { @Override public void run() {
                while (true) {
                    try { m.step(); } catch (Throwable ignored) { }
                    try { Thread.sleep(POST_MS); } catch (InterruptedException e) { return; }
                }
            } }, "main-watchdog");
            t.setDaemon(true);
            t.start();
        } catch (Throwable ignored) { }
    }

    /** Writes one stall file per stall: stacks at the moment the stall is seen, the length updated as it grows and when it ends. Watchdog thread only. */
    private static final class StallWriter {
        private final Context app;
        private File file;
        private String body = "";
        private long startWall;
        StallWriter(Context app) { this.app = app; }

        void started(long postedAtUptime, long soFarMs) {
            try {
                if (android.os.Debug.isDebuggerConnected()) { file = null; return; }
                startWall = System.currentTimeMillis() - (SystemClock.uptimeMillis() - postedAtUptime);
                File d = dir(app); if (!d.isDirectory()) d.mkdirs();
                file = new File(d, STALL_PREFIX + stamp(startWall) + ".txt");
                body = stacks();
                if (body.length() > STALL_BODY_CAP) body = body.substring(0, STALL_BODY_CAP) + "\n[cut at " + (STALL_BODY_CAP / 1000) + " K characters by MG Heart; the main thread is first]\n";      // review: stays under the Full pull's 516 KB member limit
                write(soFarMs, false);
                rotate(d, STALL_PREFIX, KEEP_STALLS);
                log(String.format(Locale.UK, "MAIN_STALL %.1f s (still stalled) file=%s", soFarMs / 1000.0, file.getName()));
            } catch (Throwable ignored) { }
        }

        void update(long ms, boolean ended) {
            try {
                if (file == null) return;
                write(ms, ended);
                if (ended) { log(String.format(Locale.UK, "MAIN_STALL %.1f s (ended) file=%s", ms / 1000.0, file.getName())); file = null; body = ""; }
            } catch (Throwable ignored) { }
        }

        private void write(long ms, boolean ended) throws java.io.IOException {
            String ver = "";
            try { ver = BuildConfig.VERSION_NAME + " (" + BuildConfig.VERSION_CODE + ")"; } catch (Throwable ignored) { }
            String txt = stallText(ver, processName(), android.os.Process.myPid(), startWall, System.currentTimeMillis(), ms, ended, body);
            try (OutputStream os = new FileOutputStream(file)) { os.write(txt.getBytes("UTF-8")); }
        }

        private static String stacks() {
            Thread mt = Looper.getMainLooper().getThread();
            return stacksText(mt, mt.getStackTrace(), Thread.getAllStackTraces());
        }
    }

    /** The whole text of a stall file. Pure. */
    static String stallText(String ver, String process, int pid, long startWall, long nowWall, long ms, boolean ended, String body) {
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.UK);
        return "MG Heart main-thread stall (a no-op is posted to the main thread every 1 s; a stall is one not run after 4 s)\n"
                + "app=" + ver + " process=" + process + " pid=" + pid + "\n"
                + "started=" + f.format(new Date(startWall)) + " (phone time the unanswered no-op was posted)\n"
                + String.format(Locale.UK, "stall_s=%.1f %s\n", ms / 1000.0, ended ? "(ended: total length)" : "(still stalled when written)")
                + "written=" + f.format(new Date(nowWall)) + "\n\n" + body;
    }

    /** The main thread's stack, then every live thread of the process (as Thread.getAllStackTraces gave them). Pure. */
    static String stacksText(Thread main, StackTraceElement[] mainSt, Map<Thread, StackTraceElement[]> all) {
        StringBuilder s = new StringBuilder();
        threadBlock(s, main, mainSt, 400);
        s.append("\n--- all live threads of the app process (").append(all.size()).append("), taken just after the main stack ---\n");
        for (Map.Entry<Thread, StackTraceElement[]> e : all.entrySet()) { s.append('\n'); threadBlock(s, e.getKey(), e.getValue(), 80); }
        return s.toString();
    }

    /** One thread: "name" [daemon] prio=N tid=N STATE, then "  at frame" lines (at most max). Pure. */
    static void threadBlock(StringBuilder s, Thread t, StackTraceElement[] st, int max) {
        s.append('"').append(t.getName()).append('"').append(t.isDaemon() ? " daemon" : "").append(" prio=").append(t.getPriority()).append(" tid=").append(t.getId()).append(' ').append(t.getState()).append('\n');
        int n = 0;
        for (StackTraceElement el : st) { if (n++ >= max) { s.append("  ... ").append(st.length - max).append(" more\n"); break; } s.append("  at ").append(el).append('\n'); }
    }

    // ------------------------------------------------------------------ (c) summary for the Strap data page
    /** At most 6 short lines about the saved anr_trace / stall files, newest first: kind, time, size (stall length), file name, first frame of the main
     *  thread (and the first app frame when the first frame is not the app's). Empty when there are none. Never throws. */
    public static List<String> summaryLines(Context c) {
        List<String> out = new ArrayList<>();
        try {
            File[] fs = dir(c).listFiles();
            if (fs == null) return out;
            List<File> mine = new ArrayList<>();
            for (File f : fs) { String n = f.getName(); if (f.isFile() && n.endsWith(".txt") && (n.startsWith(TRACE_PREFIX) || n.startsWith(STALL_PREFIX))) mine.add(f); }
            File[] a = mine.toArray(new File[0]);
            Arrays.sort(a, new java.util.Comparator<File>() { @Override public int compare(File x, File y) { return timeKey(y.getName()).compareTo(timeKey(x.getName())); } });
            SharedPreferences p = null;
            try { p = c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE); } catch (Throwable ignored) { }
            for (File f : a) {
                if (out.size() >= MAX_SUMMARY) break;
                try { out.add(summaryLine(f, p == null ? null : p.getString("m_" + f.getName(), null))); } catch (Throwable ignored) { }
            }
        } catch (Throwable ignored) { }
        return out;
    }

    /** yyyyMMdd_HHmmss part of a file name ("" when absent). Pure. */
    static String timeKey(String n) {
        String r = n.startsWith(TRACE_PREFIX) ? n.substring(TRACE_PREFIX.length()) : n.startsWith(STALL_PREFIX) ? n.substring(STALL_PREFIX.length()) : n;
        return r.length() >= 15 ? r.substring(0, 15) : r;
    }

    /** "5 Dec 16:50:48" from a yyyyMMdd_HHmmss key, or the key itself. Pure. */
    static String niceTime(String key) {
        try { return new SimpleDateFormat("d MMM HH:mm:ss", Locale.UK).format(new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.UK).parse(key)); } catch (Throwable t) { return key; }
    }

    static String summaryLine(File f, String meta) {
        String n = f.getName();
        boolean stall = n.startsWith(STALL_PREFIX);
        String kind = stall ? "Stall" : "ANR";
        if (!stall && meta != null && meta.startsWith("native")) kind = "Native crash";
        String[] hd = scan(f);                                          // {stall_s, main frame}
        StringBuilder s = new StringBuilder(kind);
        if (stall && hd[0] != null) s.append(' ').append(hd[0]).append(" s");
        s.append(' ').append(niceTime(timeKey(n))).append(", ").append(Math.max(1L, (f.length() + 1023) / 1024)).append(" KB, ").append(n);
        s.append(hd[1] != null ? "; main: " + hd[1] : stall ? "" : "Native crash".equals(kind) ? "; tombstone, no Java stack" : "; no main-thread stack in it");
        return s.toString();
    }

    /** {stall length text or null, shortened first frame of the "main" thread block (plus the first com.noop frame when the first is not one) or null}. Reads at most 512 KB. Pure Java. */
    static String[] scan(File f) {
        String stallS = null, first = null, app = null;
        try (BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(f), "UTF-8"))) {
            String ln; long read = 0; boolean inMain = false;
            while ((ln = r.readLine()) != null && (read += ln.length() + 1) < TRACE_CAP + 4096) {
                if (stallS == null && ln.startsWith("stall_s=")) { int sp = ln.indexOf(' '); stallS = ln.substring(8, sp > 8 ? sp : ln.length()); }
                if (!inMain) { if (ln.startsWith("\"main\"")) inMain = true; continue; }
                String t = ln.trim();
                if (t.isEmpty() || t.startsWith("\"")) break;                       // end of the main thread's block
                if (!t.startsWith("at ")) continue;                                 // "| group=", "native: #00 pc ..." lines of a system trace
                String fr = shortFrame(t.substring(3));
                if (first == null) { first = fr; if (t.contains("com.noop.")) break; }
                else if (t.contains("com.noop.")) { app = fr; break; }
            }
        } catch (Throwable ignored) { }
        return new String[] {stallS, first == null ? null : app == null ? first : first + " < " + app};
    }

    /** "android.database.sqlite.SQLiteConnectionPool.waitForConnection(SQLiteConnectionPool.java:1012)" -> "SQLiteConnectionPool.waitForConnection:1012". Pure. */
    static String shortFrame(String fr) {
        String m = fr, line = "";
        int p = fr.indexOf('(');
        if (p > 0) {
            m = fr.substring(0, p);
            int c = fr.lastIndexOf(':'), q = fr.lastIndexOf(')');
            if (c > p && q > c) line = ":" + fr.substring(c + 1, q);
            else if (fr.contains("Native Method") || fr.contains("Native method")) line = " (native)";
        }
        int d2 = m.lastIndexOf('.'), d1 = d2 > 0 ? m.lastIndexOf('.', d2 - 1) : -1;
        return (d1 >= 0 ? m.substring(d1 + 1) : m) + line;
    }

    // ------------------------------------------------------------------ (d) Full pull members
    /** The anr_trace_*.txt and stall_*.txt files changed in the 7 days before nowMs, by name (oldest first). Never throws. */
    static LinkedHashMap<String, byte[]> pullMembers(Context c, long nowMs) {
        LinkedHashMap<String, byte[]> out = new LinkedHashMap<>();
        try { out = pullMembers(dir(c), nowMs); } catch (Throwable ignored) { }
        return out;
    }

    /** As pullMembers(c, nowMs) for a folder. Pure Java. */
    static LinkedHashMap<String, byte[]> pullMembers(File d, long nowMs) {
        LinkedHashMap<String, byte[]> out = new LinkedHashMap<>();
        File[] fs = d == null ? null : d.listFiles();
        if (fs == null) return out;
        Arrays.sort(fs);
        for (File f : fs) {
            String n = f.getName();
            if (!f.isFile() || !n.endsWith(".txt") || !(n.startsWith(TRACE_PREFIX) || n.startsWith(STALL_PREFIX))) continue;
            if (f.lastModified() < nowMs - PULL_DAYS_MS || f.length() > TRACE_CAP + 4096L) continue;
            try { out.put(n, Files.readAllBytes(f.toPath())); } catch (Throwable ignored) { }
        }
        return out;
    }

    /** The manifest.txt line for the members above. Pure. */
    static String manifestLine(Map<String, byte[]> m) {
        int tr = 0, st = 0;
        for (String n : m.keySet()) { if (n.startsWith(TRACE_PREFIX)) tr++; else if (n.startsWith(STALL_PREFIX)) st++; }
        return "ANR traces and main-thread stalls of the last 7 days: " + (m.isEmpty() ? "none saved"
                : tr + " anr_trace_*.txt (system trace of an ANR or native-crash exit) and " + st + " stall_*.txt (main thread not answering for 4 s or more, all thread stacks)");
    }
}
