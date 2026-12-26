package com.noop.mgecg;

// FILE VERSION 0.155.0 (25 Dec 2026): (CHEST3) NEW. The screen of a guided chest recording while it runs (copy A): where the clip is or goes in large letters, how long it stays, what comes next, and one big button for the thumb: this place again
//   at the end. It opens when the recording starts and closes when it stops. It only shows LeadClip.Live, which RunCheckLog feeds once a second; closing it changes nothing. NOT RUN ON A DEVICE.

import android.app.Activity;
import android.app.Dialog;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

final class LeadClipPage {
    private LeadClipPage() { }

    static void open(final Activity a) {
        try {
            if (a == null || a.isFinishing() || a.isDestroyed()) return;
            final LinearLayout col = new LinearLayout(a); final Dialog d = RunUi.screen(a, "Lie still, arm down after each move", "Chest recording", col); if (d.getWindow() != null) d.getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            final TextView big = RunUi.t(a, "", 40, RunUi.INK, 600), line = RunUi.t(a, "", 18, RunUi.TEAL, 500), more = RunUi.t(a, "", 15, RunUi.GOLD, 500); big.setGravity(Gravity.CENTER); line.setGravity(Gravity.CENTER); more.setGravity(Gravity.CENTER); big.setMinLines(2); line.setMinLines(2);
            col.addView(big, RunUi.lp(a, -1, -2, 48)); col.addView(line, RunUi.lp(a, -1, -2, 20)); col.addView(more, RunUi.lp(a, -1, -2, 14));
            final Handler h = new Handler(Looper.getMainLooper()); final Runnable[] paint = new Runnable[1]; final long t0 = System.currentTimeMillis();
            final TextView again = RunUi.button(a, "This place again at the end", true, new Runnable() { @Override public void run() { LeadClip.Live c = RunCheckLog.clipNow(); if (c != null && !c.over) { c.askAgain(); h.removeCallbacks(paint[0]); paint[0].run(); } } }); again.setTextSize(18); again.setMinHeight(RunUi.dp(a, 96)); again.setMinimumHeight(RunUi.dp(a, 96));
            col.addView(again, RunUi.lp(a, -1, -2, 40)); col.addView(RunUi.t(a, "Closing this screen does not stop the recording.", 13, RunUi.MUT, 400), RunUi.lp(a, -1, -2, 20));
            paint[0] = new Runnable() { @Override public void run() {
                try {
                    if (!d.isShowing()) return; if (a.isFinishing() || a.isDestroyed()) { d.dismiss(); return; } LeadClip.Live c = RunCheckLog.clipNow(); if (c == null) { if (System.currentTimeMillis() - t0 > 5000L) { d.dismiss(); return; } h.postDelayed(this, 500L); return; }
                    big.setText(c.big()); line.setText(c.line()); StringBuilder b = new StringBuilder(); for (String p : c.again) b.append(b.length() == 0 ? "Again at the end: " : ", ").append(LeadClip.place(p)); if (c.stopS < LeadClip.STOP_S) b.setLength(0); more.setText(b.length() == 0 ? "" : b + ", if there is time.");
                    again.setVisibility(c.over || c.stopS < LeadClip.STOP_S ? android.view.View.INVISIBLE : android.view.View.VISIBLE);
                } catch (Throwable ignored) { } h.postDelayed(this, 500L);
            } };
            d.show(); paint[0].run();
        } catch (Throwable ignored) { }
    }
}
