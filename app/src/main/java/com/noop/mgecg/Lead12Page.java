package com.noop.mgecg;

// FILE VERSION 0.155.0 (25 Dec 2026): (CHEST3) NEW. The 12-lead page: the averaged beat of the newest one-clip recording (or of the newest one-strap session) in 12 leads, the P wave, S dip and U wave from the lead that shows each best,
//   how well what was recorded twice repeats, and how many beats stand behind each lead. It reads the lead packets this copy holds (worker thread) and works them out with Lead12; it stores and sends nothing.
//   Opened from the gel-pad session and, after a one-clip recording, in place of the lead run card. NOT RUN ON A DEVICE.

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TimeZone;

final class Lead12Page {
    private Lead12Page() { }

    /** Copy A shows it; onDismiss (null = none) runs once when it closes. False = it could not open (onDismiss will not run). */
    static boolean open(final Activity a, final Runnable onDismiss) {
        try {
            final LinearLayout col = new LinearLayout(a); final Dialog d = RunUi.screen(a, "Gel pads, lying down", "12 leads", col); final Context app = a.getApplicationContext();
            d.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() { @Override public void onDismiss(android.content.DialogInterface x) { LeadLink.onChange = null; if (onDismiss != null) try { onDismiss.run(); } catch (Throwable ignored) { } } });
            col.addView(RunUi.t(a, "Working it out\u2026", 14, RunUi.MUT, 400), RunUi.lp(a, -1, -2, 16)); d.show(); fill(a, d, col, app);
            final Runnable again = new Runnable() { @Override public void run() { fill(a, d, col, app); } };
            LeadLink.onChange = new Runnable() { @Override public void run() { col.removeCallbacks(again); col.postDelayed(again, 1500L); } };      // the packets of straps B and C come in one by one
            return true;
        } catch (Throwable e) { return false; }
    }

    private static void fill(final Activity a, final Dialog d, final LinearLayout col, final Context app) {
        new Thread(new Runnable() { @Override public void run() {
            Lead12.Result r = null; try { r = read(app); } catch (Throwable ignored) { } final Lead12.Result x = r == null ? new Lead12.Result() : r;
            col.post(new Runnable() { @Override public void run() { try { if (d.isShowing() && !a.isFinishing() && !a.isDestroyed()) draw(a, col, x); } catch (Throwable ignored) { } } });
        } }, "lead-12").start();
    }
    /** Worker thread. The runs with the breath held and sitting up stay out: they are not the same state. */
    static Lead12.Result read(Context app) {
        Set<String> skip = new HashSet<>(); for (RunCheck.Rec r : RunCheckLog.all(app)) if (LeadPads.S_HOLD.equals(r.step) || LeadPads.S_SIT.equals(r.step)) skip.add(r.run + "|" + r.triAt);
        List<LeadPacket> all = LeadStore.all(LeadLink.dir(app)); return Lead12.of(all, skip, LeadPadsPage.plans(app));
    }

    private static void draw(final Activity a, LinearLayout col, Lead12.Result r) {
        col.removeAllViews(); col.addView(RunUi.t(a, Lead12.head(r), 18, RunUi.INK, 600), RunUi.lp(a, -1, -2, 14)); col.addView(RunUi.t(a, Lead12.sub(r, TimeZone.getDefault()), 13.5f, RunUi.MUT, 400), RunUi.lp(a, -1, -2, 4));
        if (r.ok()) {
            final Lead12View v = new Lead12View(a); v.set(r); final HorizontalScrollView hs = new HorizontalScrollView(a); hs.setHorizontalScrollBarEnabled(false); final int w = a.getResources().getDisplayMetrics().widthPixels - RunUi.dp(a, 36);
            v.wide = w; hs.addView(v, new ViewGroup.LayoutParams(w, -2)); col.addView(hs, RunUi.lp(a, -1, -2, 12));
            final android.widget.TextView[] b = new android.widget.TextView[1]; b[0] = RunUi.button(a, "Larger", false, new Runnable() { @Override public void run() { boolean big = v.wide == w; v.wide = big ? w * 5 / 2 : w; v.requestLayout(); b[0].setText(big ? "Fit the width" : "Larger"); b[0].setContentDescription(b[0].getText()); } });
            col.addView(b[0], RunUi.lp(a, -1, -2, 10)); col.addView(RunUi.t(a, Lead12.MARKS, 13, RunUi.MUT, 400), RunUi.lp(a, -1, -2, 8)); col.addView(RunUi.t(a, Lead12.foot(r), 13, RunUi.GOLD, 500), RunUi.lp(a, -1, -2, 6));
            for (String[] c : Lead12.cards(r)) { LinearLayout g = RunUi.glass(a, 20, 14); g.addView(RunUi.t(a, c[0], 16, RunUi.INK, 600)); g.addView(RunUi.t(a, c[1], 14, RunUi.INK, 400), RunUi.lp(a, -1, -2, 6)); col.addView(g, RunUi.lp(a, -1, -2, 12)); }
        }
        if (!r.notes.isEmpty()) { LinearLayout g = RunUi.glass(a, 20, 14); g.addView(RunUi.caps(a, "KEEP IN MIND", RunUi.GOLD)); for (String s : r.notes) g.addView(RunUi.t(a, s, 13.5f, RunUi.INK, 400), RunUi.lp(a, -1, -2, 6)); col.addView(g, RunUi.lp(a, -1, -2, 12)); }
        if (r.ok()) {
            List<String> t = Lead12.againRows(r); if (!t.isEmpty()) { LinearLayout g = RunUi.glass(a, 20, 14); g.addView(RunUi.caps(a, "RECORDED TWICE", RunUi.MUT)); for (String s : t) g.addView(RunUi.t(a, s, 13.5f, RunUi.INK, 400), RunUi.lp(a, -1, -2, 6)); col.addView(g, RunUi.lp(a, -1, -2, 12)); }
            LinearLayout g = RunUi.glass(a, 20, 14); g.addView(RunUi.caps(a, "EACH LEAD", RunUi.MUT)); for (String s : Lead12.rows(r)) g.addView(RunUi.t(a, s, 13, RunUi.INK, 400), RunUi.lp(a, -1, -2, 6)); if (r.places > 0) g.addView(RunUi.t(a, Lead12.sizes(r), 13, RunUi.MUT, 400), RunUi.lp(a, -1, -2, 8)); col.addView(g, RunUi.lp(a, -1, -2, 12));
        }
        if (a instanceof NewLookActivity && !CopyB.B && !CopyB.H) col.addView(RunUi.button(a, "Back to the gel-pad session", !r.ok(), new Runnable() { @Override public void run() { LeadPadsPage.wantBack(); LeadPage.fromResult(a); } }), RunUi.lp(a, -1, -2, 16));
    }
}
