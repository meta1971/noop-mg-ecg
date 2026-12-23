package com.noop.mgecg;

// FILE VERSION 0.151.0 (23 Dec 2026): (MGLAB) NEW. The self-check's hold on the run, in the main process: starts only from his tap, watches twice a second for a reading, a lead run, a pull,
// a capture, a low battery or a warm phone, lets the run go at once then and takes it up again 20 s after it is over. It keeps nothing but the result files in files/selfcheck.

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.ServiceConnection;
import android.os.BatteryManager;
import android.os.IBinder;
import android.os.SystemClock;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;

final class SelfCheck {
    private SelfCheck() {}

    static final int IDLE = 0, RUNNING = 1, WAITING = 2, FAILED = 3;
    static final class Snap { final int state, done; final String text; Snap(int s, int d, String t) { state = s; done = d; text = t; } }
    private static volatile Snap snap = new Snap(IDLE, 0, "");
    private static volatile boolean stop;
    private static boolean live;      // under the class lock: a watcher runs

    static Snap snapshot() { return snap; }
    static boolean active() { int s = snap.state; return s == RUNNING || s == WAITING; }

    static File dir(Context c) { File d = new File(c.getFilesDir(), "selfcheck"); d.mkdirs(); return d; }
    static File mine(Context c) { return new File(dir(c), SelfCheckModel.fileName(BuildConfig.VERSION_CODE)); }
    static String version() { return SelfCheckModel.shortVersion(BuildConfig.VERSION_NAME); }

    private static byte[] asset(Context c, String name) throws IOException {
        try (InputStream in = c.getAssets().open(name)) {
            ByteArrayOutputStream o = new ByteArrayOutputStream(SelfCheckModel.ASSET_BYTES + 1024); byte[] b = new byte[65536];
            for (int k; (k = in.read(b)) > 0; ) o.write(b, 0, k);
            return o.toByteArray();
        }
    }
    /** The pack, checked. Slow (unpacks 5 MB): never on the UI thread. */
    static MglPack pack(Context c) throws IOException { return MglPack.openPinned(asset(c, SelfCheckModel.ASSET), SelfCheckModel.ASSET_BYTES, SelfCheckModel.ASSET_SHA256); }
    /** The answers of the test made when this version was built (assets/af200_ref.tsv), as text. */
    static String refText(Context c) { try { return new String(asset(c, SelfCheckModel.REF_ASSET), "UTF-8"); } catch (Throwable t) { return ""; } }

    /** His tap on Start, Continue or Run again. */
    static void start(Context c0) {
        final Context c = c0.getApplicationContext();
        synchronized (SelfCheck.class) {
            if (live) return;
            live = true; stop = false; snap = new Snap(RUNNING, 0, "Starting");
        }
        Thread t = new Thread(new Runnable() { @Override public void run() {
            Snap end = new Snap(FAILED, 0, "It stopped with an error.");
            try { end = watch(c); }
            catch (Throwable e) { end = new Snap(FAILED, 0, e instanceof IOException && e.getMessage() != null ? "It stopped: " + e.getMessage() + "." : "It stopped with an error (" + e.getClass().getSimpleName() + ")."); }
            finally { synchronized (SelfCheck.class) { live = false; snap = end; } }
        } }, "selfcheck-watch");
        t.setPriority(Thread.MIN_PRIORITY); t.start();
    }
    static void stop() { stop = true; }

    private static Snap watch(Context c) throws Exception {
        MglPack p = pack(c); int all = p.recs.size(); String sha8 = p.sha8; java.util.List<String> ids = new java.util.ArrayList<>(); for (MglPack.Rec r : p.recs) ids.add(r.id);
        p = null;      // the signals are read in the other process
        File out = mine(c); String old = MglRun.head(out);
        String head = SelfCheckModel.nextHead(old, MglRun.read(out).keySet().containsAll(ids), version(), BuildConfig.VERSION_CODE, sha8);
        ServiceConnection held = null; boolean hot = false; long clearAt = 0L, movedAt = SystemClock.uptimeMillis(); int last = -1;
        try {
            while (true) {
                int done = head.equals(MglRun.head(out)) ? MglRun.read(out).size() : 0;
                if (done >= all) return new Snap(IDLE, done, "");
                if (stop) return new Snap(IDLE, done, "Stopped at " + done + " of " + all + ". What is done is kept.");
                long now = SystemClock.uptimeMillis(); double[] b = battery(c);
                String why; try { why = SelfCheckModel.waitFor(busy(c), (int) b[0], b[1], hot); } catch (Throwable t) { why = "Waiting: the app is busy."; }
                hot = why.contains("warm");
                if (!why.isEmpty()) {
                    if (held != null) { c.unbindService(held); held = null; }
                    clearAt = now + SelfCheckModel.QUIET_AFTER_MS; snap = new Snap(WAITING, done, why + " The check goes on by itself afterwards.");
                } else if (now < clearAt) snap = new Snap(WAITING, done, "Going on in a few seconds.");
                else {
                    if (held == null) { held = bind(c, head, out.getName()); movedAt = now; last = -1; }
                    if (done != last) { last = done; movedAt = now; }
                    if (now - movedAt > SelfCheckModel.STALL_MS) return new Snap(FAILED, done, "It stopped: no new answer for 3 minutes. Check the free space on the phone, then tap Continue.");
                    snap = new Snap(RUNNING, done, done + " of " + all);
                }
                Thread.sleep(held != null ? 500L : 2000L);      // waiting can last a night (low battery): look less often then
            }
        } finally { if (held != null) try { c.unbindService(held); } catch (Throwable ignored) { } }
    }

    private static ServiceConnection bind(Context c, String head, String file) throws IOException {
        ServiceConnection s = new ServiceConnection() { @Override public void onServiceConnected(ComponentName n, IBinder b) { } @Override public void onServiceDisconnected(ComponentName n) { } };
        Intent i = new Intent(c, SelfCheckService.class).putExtra(SelfCheckService.EXTRA_HEAD, head).putExtra(SelfCheckService.EXTRA_FILE, file);
        if (!c.bindService(i, s, Context.BIND_AUTO_CREATE | Context.BIND_NOT_FOREGROUND)) { try { c.unbindService(s); } catch (Throwable ignored) { } throw new IOException("Android did not start it"); }
        return s;
    }

    /** What runs now and comes first, in plain words; "" = nothing. */
    static String busy(Context c) {
        String s = MainActivity.busy151(System.currentTimeMillis());
        if (!s.isEmpty()) return s;
        if (RawCapture.running(c, System.currentTimeMillis())) return "a motion capture is running";
        if (ReadingPull.busy()) return "a reading is being fetched";
        if (ExportJob.snapshot().running || ExportAll.running()) return "an export is running";
        return "";
    }
    /** {percent, degrees C}; -1 / NaN = not known. */
    static double[] battery(Context c) {
        try {
            Intent i = c.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (i == null) return new double[] { -1, Double.NaN };
            int l = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1), s = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100), t = i.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Integer.MIN_VALUE);
            return new double[] { l < 0 || s <= 0 ? -1 : 100.0 * l / s, t == Integer.MIN_VALUE || t == 0 ? Double.NaN : t / 10.0 };
        } catch (Throwable e) { return new double[] { -1, Double.NaN }; }
    }
    /** The newest complete result of an older version on this phone with the same pack: {file}, or null. */
    static File older(Context c, MglPack p) {
        for (String n : SelfCheckModel.olderFirst(dir(c).list(), BuildConfig.VERSION_CODE)) {
            File f = new File(dir(c), n);
            try { if (SelfCheckModel.samePack(MglRun.head(f), p.sha8) && SelfCheckModel.count(p, MglRun.read(f)).complete()) return f; } catch (Throwable ignored) { }
        }
        return null;
    }
}
