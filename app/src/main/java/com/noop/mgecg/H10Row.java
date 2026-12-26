package com.noop.mgecg;

// FILE VERSION 0.153.0 (24 Dec 2026): (BODYFIX) no work while the page is not on the screen.
// FILE VERSION 0.153.0 (24 Dec 2026): (BELT) NEW. His word, 24 Dec 09:05: 'make starting the H10 recording more easily accessible'. A slim row, 'Chest belt (H10)', its state in words and one button, on Today and on
//   the ECG tab. The recorder is the Day logger's own (PolarH10 through H10Control); the permission is asked as there (request 51) and the 2 s tick starts the belt once it is given (as H10Panel). Copies A and H only:
//   copies B and C must never take the one belt. Quiet while no H10 was ever used. No Bluetooth call here. NOT RUN ON A DEVICE.

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

final class H10Row {
    private H10Row() { }

    private static final long TICK_MS = 2000L;
    /** The permission question asked here (0 = none), and the last touch: static, because the tabs are built again while they are open. Main thread. */
    private static long askedMs, touchMs;

    private static int dp(Context c, float v) { return Math.round(HealthViews.dp(c, v)); }

    /** The row, or null in copies B and C. */
    static View build(final Activity a) {
        if (CopyB.B) return null;
        final Context app = a.getApplicationContext();
        final LinearLayout row = new LinearLayout(a); row.setGravity(Gravity.CENTER_VERTICAL); row.setMinimumHeight(dp(a, 60));
        LinearLayout left = new LinearLayout(a); left.setOrientation(LinearLayout.VERTICAL);
        final TextView name = HeartGraph.label(a, H10RowRule.NAME, 14, HealthViews.INK, 600), st = HeartGraph.label(a, "", 12.5f, HealthViews.MUT, 400); st.setLineSpacing(0, 1.15f);
        left.addView(name, new LinearLayout.LayoutParams(-1, -2)); left.addView(st, HeartGraph.lp(a, -1, -2, 2));
        TextView see = HeartGraph.label(a, "See it live  \u203a", 14, HealthViews.BLUE, 600); left.addView(see, HeartGraph.lp(a, -1, -2, 6)); left.setMinimumHeight(dp(a, 48)); HealthActivity.asButton(left);      // 0.155.0 BELTLIVE
        left.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { try { BeltLiveActivity.open(a); } catch (Throwable ignored) { } } });      // 0.155.0 BELTLIVE
        row.addView(left, new LinearLayout.LayoutParams(0, -2, 1f));
        final TextView btn = HeartGraph.pill(a, "START", HealthViews.BLUE, 0xFF05131E); btn.setGravity(Gravity.CENTER); btn.setMinHeight(dp(a, 48)); btn.setMinWidth(dp(a, 92)); btn.setSingleLine(true); HealthActivity.asButton(btn);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-2, -2); bp.leftMargin = dp(a, 12); row.addView(btn, bp);
        btn.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) {
            try { touch(a, app, row, name, st, btn); } catch (Throwable e) { say(app, "The chest belt could not be started (" + e.getClass().getSimpleName() + ")."); }
        } });
        final Handler h = new Handler(Looper.getMainLooper());
        final Runnable tick = new Runnable() { @Override public void run() { if (!row.isAttachedToWindow()) return; if (row.getWindowVisibility() == View.VISIBLE) show(app, row, name, st, btn); h.postDelayed(this, TICK_MS); } };
        row.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(View v) { h.removeCallbacks(tick); h.post(tick); }
            @Override public void onViewDetachedFromWindow(View v) { h.removeCallbacks(tick); }
        });
        show(app, row, name, st, btn);
        return row;
    }

    private static H10RowRule.Line now(Context app) {
        long t = System.currentTimeMillis(); boolean w = PolarH10.wanted;
        return H10RowRule.line(w, PolarH10.recordToFile, w ? PolarH10.lastDataAgeMs() : -1L, PolarH10.readingsOnly && t > PolarH10.ecgUntilMs, t - PolarH10.startMs, PolarH10.hrNow(), w ? "" : PolarH10.status(), PolarH10.known(app),
                !H10Control.essentialMissing(app).isEmpty(), askedMs > 0L, BodyLink.beltOurs() ? "live body" : BodyRec.beltOurs() ? "recording" : "");
    }

    private static void touch(final Activity a, final Context app, final View row, final TextView name, final TextView st, final TextView btn) {
        long t = System.currentTimeMillis(); if (t >= touchMs && t - touchMs < H10RowRule.REST_MS) return; touchMs = t;
        String word = now(app).button; if (!word.contentEquals(btn.getText())) { show(app, row, name, st, btn); return; }      // it changed under his finger: shown first, done at the next touch
        if (word.equals("KEEP ON")) { BodyLink.beltKeep(); say(app, "The chest belt stays on until you stop it."); }
        else if (word.equals("STOP")) {
            final int no = PolarH10.starts; final long ran = t - PolarH10.startMs;
            if (PolarH10.lastDataAgeMs() >= 0L && H10RowRule.asks(ran)) {
                new AlertDialog.Builder(a).setTitle("Stop the chest belt?").setMessage(H10RowRule.ask(ran)).setNegativeButton("Leave it on", null)
                        .setPositiveButton("Stop", new DialogInterface.OnClickListener() { @Override public void onClick(DialogInterface d, int i) { touchMs = System.currentTimeMillis(); if (PolarH10.starts == no) stop(app); } }).show();
                return;
            }
            stop(app);
        } else if (!H10Control.essentialMissing(app).isEmpty()) { askedMs = t; a.requestPermissions(PolarH10.missingPermissions(a), H10Panel.PERM_REQ); }
        else { askedMs = 0L; H10Control.start(app); }
        show(app, row, name, st, btn);
    }

    private static void stop(Context app) { BodyLink.beltByHand(); boolean was = PolarH10.lastDataAgeMs() >= 0L; H10Control.stop(app); if (was) say(app, "Chest belt stopped. The files are saved."); }

    private static void show(Context app, View row, TextView name, TextView st, TextView btn) {
        try {
            if (askedMs > 0L) {      // a start owed to the permission
                if (H10Control.essentialMissing(app).isEmpty()) { askedMs = 0L; if (!PolarH10.wanted) H10Control.start(app); }
                else if (System.currentTimeMillis() - askedMs > H10Panel.PERM_WAIT_MS) askedMs = 0L;
            }
            H10RowRule.Line l = now(app); boolean quiet = l.look == H10RowRule.QUIET, go = l.button.equals("START") || l.button.equals("RECORD");
            if (!l.text.contentEquals(st.getText())) st.setText(l.text);
            st.setTextColor(l.look == H10RowRule.GOOD ? HealthViews.TEAL : l.look == H10RowRule.WARN ? HealthViews.GOLD : HealthViews.MUT); name.setTextColor(quiet ? HealthViews.MUT : HealthViews.INK);
            btn.setText(l.button); btn.setTextColor(quiet ? HealthViews.BLUE : go ? 0xFF05131E : HealthViews.INK); btn.setContentDescription(l.button.equals("KEEP ON") ? "Keep the chest belt on" : l.button + " the chest belt");
            android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable(); g.setCornerRadius(dp(app, 24)); g.setColor(go && !quiet ? HealthViews.BLUE : 0x1AFFFFFF); btn.setBackground(g);
            Object was = row.getTag(); if (was == null || !was.equals(quiet)) { row.setTag(quiet); row.setBackground(quiet ? null : HealthViews.glass(row.getContext(), 18)); int p = quiet ? 4 : 14; row.setPadding(dp(app, p), dp(app, 6), dp(app, quiet ? 0 : 8), dp(app, 6)); }
        } catch (Throwable ignored) { }
    }

    private static void say(Context c, String s) { try { Toast.makeText(c, s, Toast.LENGTH_LONG).show(); } catch (Throwable ignored) { } }
}
