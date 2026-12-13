package com.noop.mgecg;

import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.lang.ref.WeakReference;
import java.util.List;
import java.util.TimeZone;

// FILE VERSION 0.136.0 (12 Dec 2026, part L): NEW. The 4-device evening screen (copy A; B and C say it runs in copy A): a full-screen page in the Lead runs page's style, one numbered card per step of
// LeadEvening.STEPS with its exact words, a Done tick (SharedPreferences "lead_evening") and, where a step needs one, a button: step 1 the H10 card (H10Panel, part H) and its status line (H10Control.status,
// read off the main thread every 2 s); step 2 L1's own words and checklist and Start L1; step 3 the 4-minute timer after taping; steps 4 to 6 Start the runs of LeadEvening.STEPS (13 Dec: LBV3 / LBV2 / LBV3),
// step 6 with the minutes since R2 and a warning past 30; step 7 tonight's zip names, the Termux line of lbscore.py (selectable, Copy) and the existing "Earlier runs, results and Send again" sheet; optional
// step 8 one button per LeadEvening.MORE_RUNS (13 Dec: none, the other sites wait for the wired layout). Every Start goes
// through LeadPage.startFromProcedure: the Lead runs page picks the run and starts it exactly as its own Start does (EcgPage.leadStart: the cuff question once, then TRI-GO), so its live contact rows, voice,
// posture check, result card and automatic pulls and zip are the existing ones. Reset clears the procedure's own progress only. No strap command, no file written, nothing deleted. NOT RUN ON A DEVICE.
// Review L (0.136.0): the buttons take their run from LeadEvening.STEPS (M-b); a tick, the timer and the R2 / R4 times count only within 6 hours of being set (LeadEvening.fresh, M-c); R2 / R4 are stamped
// with the run's shared start when LeadPage's flight is ARMED (armed(), not at the tap, low L1); the H10 line shows the status as it is (no doubled "H10:"); tonight's packets and the H10 are read only while
// the screen has the window focus; the screen is dismissed when its activity finishes.
final class LeadEveningPage {
    private LeadEveningPage() { }

    private static final int INK = HealthViews.INK, MUT = HealthViews.MUT, BLUE = HealthViews.BLUE, GOLD = HealthViews.GOLD, TEAL = HealthViews.TEAL, ROSE = HealthViews.ROSE, DARK = 0xFF05131E;
    private static WeakReference<Dialog> showing = new WeakReference<>(null);

    static SharedPreferences prefs(Context c) { return c.getSharedPreferences(LeadEvening.PREFS, Context.MODE_PRIVATE); }
    /** The Done ticks in step order (a tick older than 6 hours is shown as not done: review L, M-c). */
    static boolean[] done(Context c) {
        boolean[] d = new boolean[LeadEvening.STEPS.length]; long now = System.currentTimeMillis();
        try { SharedPreferences p = prefs(c); for (int i = 0; i < d.length; i++) d[i] = ticked(p, LeadEvening.STEPS[i].id, now); } catch (Throwable ignored) { }
        return d;
    }
    private static boolean ticked(SharedPreferences p, String id, long now) { return p.getBoolean(LeadEvening.K_DONE + id, false) && LeadEvening.fresh(p.getLong(LeadEvening.K_DONE_MS + id, 0L), now); }
    /** A stored time (timer, R2, R4) when it is fresh, else 0. */
    private static long freshMs(SharedPreferences p, String key, long now) { long v = p.getLong(key, 0L); return LeadEvening.fresh(v, now) ? v : 0L; }
    /** LeadPage's flight, when a run started from this screen is ARMED: R2 / R4 get the run's shared start (review L, low L1; other steps nothing). Main thread; never throws. */
    static void armed(Context c, String stepId, long triAt) {
        try { String k = LeadEvening.startKey(stepId); if (c != null && !k.isEmpty() && triAt > 0L) prefs(c).edit().putLong(k, triAt).apply(); } catch (Throwable ignored) { }
    }
    /** The Lead runs page's row line ("Next: step 3 of 7, Bridge set-up"). */
    static String progress(Context c) { try { return LeadEvening.progressLine(done(c)); } catch (Throwable e) { return ""; } }

    private static int dp(Context c, float v) { return Math.round(HealthViews.dp(c, v)); }
    private static TextView t(Context c, String s, float sp, int color, int weight) { TextView x = HeartGraph.label(c, s, sp, color, weight); x.setIncludeFontPadding(false); x.setLineSpacing(0, 1.2f); return x; }
    private static LinearLayout.LayoutParams lp(Context c, int w, int h, float top) { return HeartGraph.lp(c, w, h, top); }
    private static LinearLayout glass(Context c, float r, int pad) { LinearLayout l = new LinearLayout(c); l.setOrientation(LinearLayout.VERTICAL); l.setBackground(HealthViews.glass(c, r)); l.setPadding(dp(c, pad), dp(c, pad), dp(c, pad), dp(c, pad)); return l; }
    private static LinearLayout hrow(Context c) { LinearLayout r = new LinearLayout(c); r.setOrientation(LinearLayout.HORIZONTAL); r.setGravity(Gravity.CENTER_VERTICAL); return r; }
    private static GradientDrawable round(Context c, int fill, float r, int stroke) { GradientDrawable g = new GradientDrawable(); g.setColor(fill); g.setCornerRadius(HealthViews.dp(c, r)); if (stroke != 0) g.setStroke(Math.max(1, dp(c, 1)), stroke); return g; }
    private static TextView caps(Context c, String s, int color) { TextView x = t(c, s, 11, color, 600); x.setLetterSpacing(0.12f); return x; }

    /** Opens the screen (copy A); B and C get one line that it runs in copy A. */
    static void open(final EcgPage p, final NewLookActivity a) {
        try {
            if (CopyB.B) { new AlertDialog.Builder(a).setTitle(LeadEvening.TITLE).setMessage(LeadEvening.ONLY_A).setPositiveButton("OK", null).show(); return; }
            Dialog old = showing.get(); if (old != null && old.isShowing()) old.dismiss();
            Screen s = new Screen(p, a);
            showing = new WeakReference<>(s.d);
            s.d.show();
            s.start();
        } catch (Throwable e) { try { a.toast(UxKit.research(a) ? "Could not open the 4-device evening: " + e : "The 4-device evening could not open; the rest works."); } catch (Throwable ignored) { } }
    }

    private static final class Screen {
        final EcgPage p; final NewLookActivity a; final Dialog d; final Handler h = new Handler(Looper.getMainLooper()); final Context app;
        final TextView[] ticks = new TextView[LeadEvening.STEPS.length]; final View[] cards = new View[LeadEvening.STEPS.length];
        TextView progress, tonight, waitLine, r2Line, h10Line, zips;
        volatile String h10 = "", tonightText = "", zipText = ""; volatile boolean h10Rec, alive = true, seen = true; boolean saidWait; int shownNext = -2;      // seen: the screen has the window focus (main thread sets it)

        Screen(EcgPage pg, NewLookActivity act) {
            p = pg; a = act; app = act.getApplicationContext();
            d = new Dialog(a);
            d.requestWindowFeature(Window.FEATURE_NO_TITLE);
            FrameLayout root = new FrameLayout(a); root.setBackgroundColor(HealthViews.BG);
            try { root.addView(new HealthActivity.GlowBg(a), new FrameLayout.LayoutParams(-1, -1)); } catch (Throwable ignored) { }
            ScrollView sv = new ScrollView(a); sv.setVerticalScrollBarEnabled(false);
            LinearLayout col = new LinearLayout(a); col.setOrientation(LinearLayout.VERTICAL); col.setPadding(dp(a, 18), dp(a, 28), dp(a, 18), dp(a, 60));
            sv.addView(col, new FrameLayout.LayoutParams(-1, -2));
            root.addView(sv, new FrameLayout.LayoutParams(-1, -1));
            build(col);
            d.setContentView(root);
            Window w = d.getWindow();
            if (w != null) { w.setBackgroundDrawable(new ColorDrawable(HealthViews.BG)); w.setLayout(-1, -1); }
            d.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() { @Override public void onDismiss(android.content.DialogInterface x) { alive = false; h.removeCallbacksAndMessages(null); } });
            paint();
        }

        private TextView button(String s, boolean strong) {
            TextView x = t(a, s, 13.5f, strong ? DARK : INK, 600); x.setGravity(Gravity.CENTER); x.setPadding(dp(a, 16), 0, dp(a, 16), 0);
            x.setBackground(round(a, strong ? GOLD : 0x14FFFFFF, 20, 0)); return x;
        }
        private void addButton(LinearLayout c, TextView b) { LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(-2, dp(a, 42)); l.topMargin = dp(a, 10); c.addView(b, l); }

        private void build(LinearLayout col) {
            LinearLayout head = hrow(a); head.setGravity(Gravity.TOP);
            TextView back = t(a, "‹", 28, INK, 300); back.setGravity(Gravity.CENTER); back.setBackground(HealthViews.glass(a, 20)); back.setContentDescription("Back to the Lead runs page");
            back.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { d.dismiss(); } });
            LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(dp(a, 48), dp(a, 48)); bp.rightMargin = dp(a, 12); head.addView(back, bp);
            LinearLayout tl = new LinearLayout(a); tl.setOrientation(LinearLayout.VERTICAL);
            tl.addView(t(a, "Straps A, B, C and the Polar H10", 13, MUT, 400));
            TextView title = t(a, "4-device evening", 28, INK, 400); title.setPadding(0, dp(a, 6), 0, 0); tl.addView(title);
            head.addView(tl, new LinearLayout.LayoutParams(0, -2, 1f));
            col.addView(head, new LinearLayout.LayoutParams(-1, -2));

            LinearLayout top = glass(a, 18, 14);
            progress = t(a, "", 14.5f, TEAL, 600); top.addView(progress);
            tonight = t(a, "Reading tonight's runs…", 12, MUT, 400); top.addView(tonight, lp(a, -1, -2, 6));
            top.addView(t(a, LeadEvening.WHY, 12, MUT, 400), lp(a, -1, -2, 6));
            TextView reset = button("Reset the ticks", false);
            reset.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) {
                new AlertDialog.Builder(a).setTitle("Reset the 4-device evening?").setMessage("Clears the Done ticks, the 4-minute timer and the R2 time of this screen. No reading, run or file is touched.")
                        .setPositiveButton("Reset", (x, y) -> { try { prefs(a).edit().clear().apply(); saidWait = false; paint(); } catch (Throwable ignored) { } }).setNegativeButton("Cancel", null).show();
            } });
            addButton(top, reset);
            col.addView(top, lp(a, -1, -2, 16));

            for (int i = 0; i < LeadEvening.STEPS.length; i++) { View c = card(i); cards[i] = c; col.addView(c, lp(a, -1, -2, 12)); }
            col.addView(t(a, "Research display from wrist straps and the H10, not a 12-lead ECG and not a diagnosis. Not run on a device in this build.", 11, MUT, 400), lp(a, -1, -2, 14));
        }

        private View card(final int i) {
            final LeadEvening.Step s = LeadEvening.STEPS[i];
            LinearLayout c = glass(a, 20, 14);
            LinearLayout hr = hrow(a);
            TextView num = t(a, String.valueOf(i + 1), 14, DARK, 600); num.setGravity(Gravity.CENTER);
            GradientDrawable g = new GradientDrawable(); g.setShape(GradientDrawable.OVAL); g.setColor(s.optional ? 0xFFB8C2D0 : TEAL); num.setBackground(g);
            hr.addView(num, new LinearLayout.LayoutParams(dp(a, 28), dp(a, 28)));
            TextView title = t(a, (s.optional ? "" : "Step " + (i + 1) + "  ·  ") + s.title, 16, INK, 600);
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, -2, 1f); tlp.leftMargin = dp(a, 10); hr.addView(title, tlp);
            TextView tick = t(a, "", 13, INK, 600); tick.setGravity(Gravity.CENTER); tick.setPadding(dp(a, 12), 0, dp(a, 12), 0);
            tick.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) {
                try { SharedPreferences pr = prefs(a); boolean was = ticked(pr, s.id, System.currentTimeMillis()); pr.edit().putBoolean(LeadEvening.K_DONE + s.id, !was).putLong(LeadEvening.K_DONE_MS + s.id, System.currentTimeMillis()).apply(); paint(); } catch (Throwable ignored) { }
            } });
            ticks[i] = tick;
            hr.addView(tick, new LinearLayout.LayoutParams(-2, dp(a, 36)));
            c.addView(hr, new LinearLayout.LayoutParams(-1, -2));
            c.addView(t(a, s.text, 13, INK, 400), lp(a, -1, -2, 10));
            switch (s.id) {
                case "h10": {
                    View panel = null; try { panel = H10Panel.build(a); } catch (Throwable ignored) { }
                    if (panel != null) c.addView(panel, lp(a, -1, -2, 10));
                    h10Line = t(a, "H10: …", 13, GOLD, 600); c.addView(h10Line, lp(a, -1, -2, 8));
                    break;
                }
                case "r1": {
                    c.addView(caps(a, s.run + "  ·  HOW TO SIT", MUT), lp(a, -2, -2, 12));
                    c.addView(t(a, TriGo.runHow(s.run), 12, MUT, 400), lp(a, -1, -2, 4));
                    c.addView(caps(a, "SIT LIKE THIS", TEAL), lp(a, -2, -2, 10));
                    for (String it : LeadPlace.checklist(s.run)) c.addView(t(a, "•  " + it, 12.5f, INK, 400), lp(a, -1, -2, 4));
                    addButton(c, runButton("Start " + s.run + " (R1)", s.run, s.id));
                    break;
                }
                case "setup": {
                    waitLine = t(a, "", 15, GOLD, 600); c.addView(waitLine, lp(a, -1, -2, 10));
                    TextView go = button("Start the 4-minute timer", true);
                    go.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { try { prefs(a).edit().putLong(LeadEvening.K_WAIT, System.currentTimeMillis()).apply(); saidWait = false; paint(); } catch (Throwable ignored) { } } });
                    addButton(c, go);
                    break;
                }
                case "r2": addButton(c, runButton("Start " + s.run + " (R2)", s.run, s.id)); break;
                case "r3": addButton(c, runButton("Start " + s.run + " (R3)", s.run, s.id)); break;
                case "r4": {
                    r2Line = t(a, "", 13.5f, GOLD, 600); c.addView(r2Line, lp(a, -1, -2, 10));
                    addButton(c, runButton("Start " + s.run + " again (R4)", s.run, s.id));
                    break;
                }
                case "send": {
                    TextView line = t(a, LeadBridge.TERMUX, 12.5f, INK, 500); line.setTypeface(android.graphics.Typeface.MONOSPACE); line.setTextIsSelectable(true);
                    line.setBackground(round(a, 0x14FFFFFF, 10, 0)); line.setPadding(dp(a, 10), dp(a, 8), dp(a, 10), dp(a, 8));
                    c.addView(line, lp(a, -1, -2, 8));
                    TextView copy = button("Copy the line", false);
                    copy.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) {
                        try { android.content.ClipboardManager cm = (android.content.ClipboardManager) a.getSystemService(Context.CLIPBOARD_SERVICE); if (cm != null) { cm.setPrimaryClip(android.content.ClipData.newPlainText("lbscore", LeadBridge.TERMUX)); a.toast("Copied: paste it in Termux."); } } catch (Throwable e) { a.toast("Could not copy; press and hold the line to select it."); }
                    } });
                    addButton(c, copy);
                    zips = t(a, "", 12.5f, INK, 400); c.addView(zips, lp(a, -1, -2, 10));
                    TextView older = button("Earlier runs, results and Send again  ›", false);
                    older.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { try { if (!p.isRunning()) LeadSheet.openMenu(p, a); } catch (Throwable ignored) { } } });
                    addButton(c, older);
                    break;
                }
                case "more": {
                    LinearLayout r = null;
                    for (int k = 0; k < LeadEvening.MORE_RUNS.length; k++) {
                        if (k % 2 == 0) { r = hrow(a); c.addView(r, lp(a, -1, -2, 10)); }
                        TextView b = runButton("Start " + LeadEvening.MORE_RUNS[k], LeadEvening.MORE_RUNS[k], s.id);
                        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(0, dp(a, 42), 1f); if (k % 2 == 1) bl.leftMargin = dp(a, 8); r.addView(b, bl);
                    }
                    break;
                }
                default: break;
            }
            return c;
        }

        private TextView runButton(String label, final String code, final String stepId) {
            TextView b = button(label, true); b.setContentDescription(label);
            b.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { startRun(code, stepId); } });
            return b;
        }

        /** Through the Lead runs page's own Start (LeadPage.startFromProcedure). R2 / R4 are stamped with the run's shared start only when its start is armed (armed(), from LeadPage's flight). */
        private void startRun(String code, String stepId) {
            try {
                if (p.isRunning()) { a.toast("A reading is running. It must end before a run starts."); return; }
                if (LeadPage.flying()) { a.toast("A run is on: start the next one when it has ended."); return; }
                d.dismiss();
                LeadPage.startFromProcedure(p, a, code, stepId);
            } catch (Throwable e) { try { a.toast("The run could not start: " + e.getClass().getSimpleName()); } catch (Throwable ignored) { } }
        }

        /** The ticks, the progress, the timer, the minutes since R2, the H10 line, tonight's runs (memory and prefs only). */
        void paint() {
            try {
                boolean[] dn = done(a); long now = System.currentTimeMillis(); SharedPreferences pr = prefs(a);
                progress.setText(LeadEvening.progressLine(dn));
                int next = LeadEvening.nextStep(dn);
                for (int i = 0; i < ticks.length; i++) {
                    boolean on = dn[i];
                    ticks[i].setText(on ? "✓ Done" : "○ Done"); ticks[i].setTextColor(on ? DARK : INK);
                    ticks[i].setBackground(round(a, on ? TEAL : 0x0DFFFFFF, 18, on ? 0 : 0x33FFFFFF));
                    ticks[i].setContentDescription("Step " + (i + 1) + (on ? ", done. Double-tap to undo." : ", not done. Double-tap when done."));
                    if (cards[i] != null) cards[i].setAlpha(on ? 0.62f : 1f);
                    if (next != shownNext && cards[i] != null) cards[i].setBackground(i == next ? round(a, HealthViews.alpha(TEAL, 0.07f), 20, HealthViews.alpha(TEAL, 0.5f)) : HealthViews.glass(a, 20));      // the next step is outlined
                }
                shownNext = next;
                long w = freshMs(pr, LeadEvening.K_WAIT, now);
                if (waitLine != null) { waitLine.setText(LeadEvening.waitText(w, now)); waitLine.setTextColor(LeadEvening.waitOver(w, now) ? TEAL : GOLD); }
                if (LeadEvening.waitOver(w, now) && !saidWait && now - (w + LeadEvening.WAIT_MS) < 60000L) { saidWait = true; try { if (LeadPage.voiceOn(a)) p.speak("Four minutes are up. Lie still, then start R2.", true); } catch (Throwable ignored) { } }
                long r2 = freshMs(pr, LeadEvening.K_R2, now), r4 = freshMs(pr, LeadEvening.K_R4, now);
                if (r2Line != null) { r2Line.setText(LeadEvening.sinceR2(r2, r4, now)); r2Line.setTextColor(LeadEvening.repeatLate(r2, r4 > r2 ? r4 : now + TriGo.LEAD_MS) ? ROSE : GOLD); }
                if (h10Line != null) { h10Line.setText(h10.isEmpty() ? "H10: …" : h10); h10Line.setTextColor(h10Rec ? TEAL : GOLD); }      // review L: the status already starts with "H10"
                if (tonight != null && !tonightText.isEmpty()) tonight.setText(tonightText);
                if (zips != null) zips.setText(zipText.isEmpty() ? "Tonight's zips: none made yet in this copy." : zipText);
            } catch (Throwable ignored) { }
        }

        /** Once a second on the main thread (memory only); a worker reads the H10 state every 2 s and tonight's packets every 10 s while the screen has the window focus (review L: not in the
         *  background, not under another dialog; the packets are read again at once when the focus comes back). The screen is dismissed when its activity finishes (review L: no leaked window). */
        void start() {
            final Runnable tick = new Runnable() { @Override public void run() {
                if (!alive || !d.isShowing() || a.isFinishing() || a.isDestroyed()) {
                    alive = false;
                    if ((a.isFinishing() || a.isDestroyed()) && d.isShowing()) try { d.dismiss(); } catch (Throwable ignored) { }
                    return;
                }
                try { Window w = d.getWindow(); seen = w != null && w.getDecorView().hasWindowFocus(); } catch (Throwable e) { seen = true; }
                paint(); h.postDelayed(this, 1000L);
            } };
            h.post(tick);
            new Thread(new Runnable() { @Override public void run() {
                int n = 0;
                while (alive && !a.isFinishing() && !a.isDestroyed()) {      // a screen whose activity died without a dismiss keeps nothing alive
                    if (!seen) { n = 0; try { Thread.sleep(2000L); } catch (InterruptedException e) { return; } continue; }      // review L: nothing read while the screen is not in front
                    try { String st = H10Control.status(app); boolean rec = H10Control.recording(app); h10 = st == null ? "" : st; h10Rec = rec; } catch (Throwable ignored) { }
                    if (n % 5 == 0) {
                        try {
                            List<LeadPacket> all = LeadStore.all(LeadLink.dir(app)); long now = System.currentTimeMillis(); TimeZone tz = TimeZone.getDefault();
                            tonightText = LeadEvening.tonightLine(all, now, tz);
                            List<String> z = LeadEvening.zipNames(all, now, tz);
                            zipText = z.isEmpty() ? "" : "Tonight's zips (Download/MGpull/, made when every copy of the run has pulled):\n" + android.text.TextUtils.join("\n", z);
                        } catch (Throwable ignored) { }
                    }
                    n++;
                    try { Thread.sleep(2000L); } catch (InterruptedException e) { return; }
                }
            } }, "lead-evening").start();
        }
    }
}
