package com.noop.mgecg;

// FILE VERSION 0.136.0 (12 Dec 2026, H10): NEW. A small Polar H10 card for any screen (the lead-run procedure screen first): title, the one-line status (H10Control.status, every 2 s
// while the card is on screen; the timer is removed when it leaves), and in copy A one Start / Stop button (H10Control.start / stop: the same recorder the Day logger starts). Copies B
// and C show "H10 is run by copy A". The Bluetooth permission is asked exactly as the Day logger asks it (PolarH10.missingPermissions, request code 51); the card does not need the
// host screen's onRequestPermissionsResult: its 2 s tick starts the H10 once the permission is granted (within 60 s of the tap). Same look as the Lead runs card (HealthViews.glass,
// HeartGraph.label / pill). No strap command and no Bluetooth call of its own. NOT RUN ON A DEVICE.

import android.app.Activity;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

final class H10Panel {
    private H10Panel() { }

    /** The Day logger's request code for the H10's Bluetooth permissions (DayLogActivity.toggleH10). */
    static final int PERM_REQ = 51;
    static final long TICK_MS = 2000L, PERM_WAIT_MS = 60000L;
    static final String NOT_HERE = "H10 is run by copy A";
    private static final int INK = HealthViews.INK, MUT = HealthViews.MUT, TEAL = HealthViews.TEAL, GOLD = HealthViews.GOLD, BLUE = HealthViews.BLUE, ROSE = HealthViews.ROSE, DARK = 0xFF05131E;

    private static int dp(Context c, float v) { return Math.round(HealthViews.dp(c, v)); }
    private static TextView t(Context c, String s, float sp, int color, int weight) { TextView x = HeartGraph.label(c, s, sp, color, weight); x.setIncludeFontPadding(false); x.setLineSpacing(0, 1.2f); return x; }

    /** The card. Never throws: a card that cannot be built is a one-line text. */
    static View build(final Activity a) {
        try {
            final boolean isA = !CopyB.B;
            final Context app = a.getApplicationContext();
            final LinearLayout c = new LinearLayout(a); c.setOrientation(LinearLayout.VERTICAL);
            c.setBackground(HealthViews.glass(a, 22)); c.setPadding(dp(a, 16), dp(a, 16), dp(a, 16), dp(a, 16));
            LinearLayout head = new LinearLayout(a); head.setOrientation(LinearLayout.HORIZONTAL); head.setGravity(Gravity.CENTER_VERTICAL);
            head.addView(t(a, "Polar H10", 16, INK, 600), new LinearLayout.LayoutParams(0, -2, 1f));
            TextView tag = t(a, "CHEST BELT", 11, TEAL, 600); tag.setLetterSpacing(0.12f); head.addView(tag);
            c.addView(head, new LinearLayout.LayoutParams(-1, -2));
            final TextView st = t(a, H10Control.status(app), 14, INK, 500);
            c.addView(st, HeartGraph.lp(a, -1, -2, 8));
            c.addView(t(a, "The 4th device of every lead run: its timing and rhythm anchor, and a 4th lead. Wet the electrodes, put the belt on, start it here; it keeps recording through the runs.", 12, MUT, 400), HeartGraph.lp(a, -1, -2, 6));
            final TextView btn;
            final long[] askedMs = { 0L };
            if (isA) {
                btn = HeartGraph.pill(a, label(), BLUE, DARK);
                btn.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) {
                    try {
                        if (PolarH10.wanted && PolarH10.recordToFile) { H10Control.stop(app); toast(a, "H10 recording stopped. The files are saved."); askedMs[0] = 0L; }
                        else if (!H10Control.essentialMissing(app).isEmpty()) { askedMs[0] = System.currentTimeMillis(); a.requestPermissions(PolarH10.missingPermissions(a), PERM_REQ); st.setText("Allow Bluetooth when asked: the H10 then starts by itself."); return; }
                        else { H10Control.start(app); askedMs[0] = 0L; }
                    } catch (Throwable e) { toast(a, "The H10 could not be started (" + e.getClass().getSimpleName() + ")."); }
                    v.postDelayed(new Runnable() { @Override public void run() { refresh(app, st, btn, askedMs); } }, 300L);
                } });
                c.addView(btn, HeartGraph.lp(a, -2, -2, 12));
            } else {
                btn = null;
                c.addView(t(a, NOT_HERE, 13, GOLD, 600), HeartGraph.lp(a, -1, -2, 12));
            }
            final Handler h = new Handler(Looper.getMainLooper());
            final Runnable[] tick = new Runnable[1];
            tick[0] = new Runnable() { @Override public void run() {
                if (!c.isAttachedToWindow()) return;
                refresh(app, st, btn, askedMs);
                h.postDelayed(this, TICK_MS);
            } };
            c.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
                @Override public void onViewAttachedToWindow(View v) { h.removeCallbacks(tick[0]); h.post(tick[0]); }
                @Override public void onViewDetachedFromWindow(View v) { h.removeCallbacks(tick[0]); }
            });
            return c;
        } catch (Throwable e) {
            TextView x = new TextView(a); x.setText("Polar H10: the card could not be drawn (" + e.getClass().getSimpleName() + ")."); return x;
        }
    }

    /** The tick: the status line, the button's word, and a start owed to a permission that has now been granted. Main thread. */
    private static void refresh(Context app, TextView st, TextView btn, long[] askedMs) {
        try {
            if (askedMs[0] > 0L) {
                boolean missing = !H10Control.essentialMissing(app).isEmpty();
                if (!missing) { askedMs[0] = 0L; H10Control.start(app); }
                else if (System.currentTimeMillis() - askedMs[0] > PERM_WAIT_MS) askedMs[0] = 0L;
                else { st.setText("Bluetooth permission is needed to find the H10 (allow it when Android asks)."); st.setTextColor(GOLD); return; }
            }
            String s = H10Control.status(app);
            st.setText(s);
            st.setTextColor(s.startsWith("H10 recording") ? TEAL : s.startsWith("H10 off (stopped") || s.startsWith("H10 no data") ? ROSE : INK);
            if (btn != null) btn.setText(label());
        } catch (Throwable ignored) { }
    }

    private static String label() {
        if (PolarH10.wanted && PolarH10.recordToFile) return "Stop H10";
        if (PolarH10.wanted) return "Record H10 (preview is on)";
        return "Start H10";
    }

    private static void toast(Context c, String s) { try { Toast.makeText(c, s, Toast.LENGTH_LONG).show(); } catch (Throwable ignored) { } }
}
