package com.noop.mgecg;

// FILE VERSION 0.151.0 (23 Dec 2026): (MGLAB) NEW. Runs the self-check in the app's process ':check'. Why its own process: EcgR16Analyzer.analyse sets lastResult, which the reading page
// uses (EcgAux), and in the logger's process the analysis would share its memory. Here nothing of the app is set up (EcgReport.appCtx stays null), so no reading, setting, usual or trend
// can be read or written; the only file it writes is the result file. It lives while SelfCheck holds the binding and stops after the recording in hand when that ends.

import android.app.Service;
import android.content.Intent;
import android.os.Binder;
import android.os.IBinder;
import android.os.Process;

import java.io.File;

public final class SelfCheckService extends Service {
    static final String EXTRA_HEAD = "head", EXTRA_FILE = "file";
    /** One worker at a time in this process, also when a stopped one is still finishing its recording. */
    private static final Object ONE = new Object();
    private volatile boolean stop;

    @Override public IBinder onBind(Intent i) {
        final String head = i == null ? null : i.getStringExtra(EXTRA_HEAD), name = i == null ? null : i.getStringExtra(EXTRA_FILE);
        if (head != null && SelfCheckModel.codeOf(name) >= 0) {
            Thread t = new Thread(new Runnable() { @Override public void run() {
                try { Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND); } catch (Throwable ignored) { }
                synchronized (ONE) {
                    if (stop) return;
                    try { MglRun.run(SelfCheck.pack(SelfCheckService.this), head, new File(SelfCheck.dir(SelfCheckService.this), name), new MglRun.Gate() { @Override public boolean go() { return !stop; } }); }
                    catch (Throwable ignored) { }      // SelfCheck sees that no answer comes and says so
                }
            } }, "selfcheck");
            t.setPriority(Thread.MIN_PRIORITY); t.start();
        }
        return new Binder();
    }
    @Override public boolean onUnbind(Intent i) { stop = true; return false; }
    @Override public void onDestroy() { stop = true; super.onDestroy(); }
}
