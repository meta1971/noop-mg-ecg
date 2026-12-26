package com.noop.mgecg;

// FILE VERSION 0.154.0 (24 Dec 2026): (PADS) the card opens the gel-pad session.
// FILE VERSION 0.151.1 (23 Dec 2026): (ASK) what is missing comes first (step test, 4-device evening), then the optional cards; every card counts its own finished runs (RunsAskStore) and his tick wins both ways; the step test shows its rungs; openAt opens the list at one card.
// FILE VERSION 0.151.0 (23 Dec 2026): (TESTLIST) the page 'Runs to do' (words and rules in RunsToDo): four cards in their order, one open at a time, a Done tick that can be undone (own preferences
//   'runs_to_do'), Start buttons that go through the existing doors only (LeadPage.startFromProcedure for lead runs, the Scale lab's own Wire check and Cell steps, the 4-device evening) and 'Send today's
//   runs' through RunsZip.send, the zip of the Readings page's 'Send day'. Copies B, C and H get one message that the list runs in copy A. NOT RUN ON A DEVICE.

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.TimeZone;

final class RunsToDoPage {
    private RunsToDoPage() { }

    private static WeakReference<Dialog> showing = new WeakReference<>(null);
    private static volatile long wantedMs; static final long WANTED_MS = 60000L;

    static SharedPreferences prefs(Context c) { return c.getSharedPreferences(RunsToDo.PREFS, Context.MODE_PRIVATE); }
    // was: static boolean[] done(Context c) { boolean[] d = new boolean[RunsToDo.CARDS.length]; try { SharedPreferences p = prefs(c); for (int i = 0; i < d.length; i++) d[i] = p.getBoolean(RunsToDo.K_DONE + RunsToDo.CARDS[i].id, false); } catch (Throwable ignored) { } return d; }      // 0.151.1 ASK (was)
    static boolean[] done(Context c) { return RunsAskStore.done(c); }      // 0.151.1 ASK

    /** The row for the top of the Lead runs card and for You > Research and tests. p = the ECG page it sits on (null = another screen). */
    static View row(final Activity a, final EcgPage p) {
        LinearLayout r = RunUi.hrow(a); r.setBackground(RunUi.round(a, HealthViews.alpha(RunUi.GOLD, 0.10f), 16, HealthViews.alpha(RunUi.GOLD, 0.40f))); r.setPadding(RunUi.dp(a, 14), RunUi.dp(a, 10), RunUi.dp(a, 12), RunUi.dp(a, 10)); r.setMinimumHeight(RunUi.dp(a, 52));
        LinearLayout x = new LinearLayout(a); x.setOrientation(LinearLayout.VERTICAL);
        x.addView(RunUi.t(a, RunsToDo.TITLE, 15, RunUi.INK, 600));
        // was: final TextView pr = RunUi.t(a, CopyB.B || CopyB.H ? "The list is in copy A" : RunsToDo.progress(done(a)), 12, RunUi.MUT, 400); x.addView(pr, RunUi.lp(a, -1, -2, 3));      // 0.151.1 ASK (was)
        final TextView pr = RunUi.t(a, CopyB.B || CopyB.H ? "The list is in copy A" : RunsAskStore.progress(a), 12, RunUi.MUT, 400); x.addView(pr, RunUi.lp(a, -1, -2, 3));      // 0.151.1 ASK
        // was: final Runnable again = new Runnable() { @Override public void run() { if (!pr.isAttachedToWindow()) return; try { pr.setText(RunsToDo.progress(done(a))); } catch (Throwable ignored) { } pr.postDelayed(this, 3000L); } };      // 0.151.1 ASK (was)
        final Runnable again = new Runnable() { @Override public void run() { if (!pr.isAttachedToWindow()) return; try { RunsAskStore.refresh(a, 20000L, null); pr.setText(RunsAskStore.progress(a)); } catch (Throwable ignored) { } pr.postDelayed(this, 3000L); } };      // 0.151.1 ASK
        if (!CopyB.B && !CopyB.H) pr.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() { @Override public void onViewAttachedToWindow(View v) { pr.removeCallbacks(again); pr.postDelayed(again, 3000L); } @Override public void onViewDetachedFromWindow(View v) { pr.removeCallbacks(again); } });
        r.addView(x, new LinearLayout.LayoutParams(0, -2, 1f)); r.addView(RunUi.t(a, "›", 22, RunUi.GOLD, 400));
        r.setContentDescription(RunsToDo.TITLE + ". Double-tap to open.");
        r.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { openFrom(a, p); } });
        return r;
    }

    // 0.151.1 ASK begin
    private static volatile String wantCard = ""; private static volatile long wantCardMs;
    /** The list with this card open ("step", "evening", "ankle", "breath"). */
    static void openAt(Activity a, EcgPage p, String card) { wantCard = card; wantCardMs = System.currentTimeMillis(); openFrom(a, p); }
    /** The place of the card asked for in the last minute; -1 = none (asked once). */
    private static int wantedCard() { String c = wantCard; long w = wantCardMs, now = System.currentTimeMillis(); wantCard = ""; return now >= w && now - w <= WANTED_MS ? RunsAsk.cardIndex(c) : -1; }
    // 0.151.1 ASK end
    /** From any screen: the ECG page, the Lead runs page and this page on top of it. */
    static void openFrom(Activity a, EcgPage p) {
        try {
            if (CopyB.B || CopyB.H) { new AlertDialog.Builder(a).setTitle(RunsToDo.TITLE).setMessage(CopyB.H ? RunsToDo.ONLY_H : RunsToDo.ONLY_A).setPositiveButton("OK", null).show(); return; }
            if (p != null && p.isRunning()) { p.openLeadPage(); return; }      // it says that a reading runs
            wantedMs = System.currentTimeMillis();
            if (p != null) { p.openLeadPage(); return; }
            NewLookActivity.pendingLeadPage = true;
            a.startActivity(new Intent(a, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT).putExtra("stay", true));
        } catch (Throwable e) { wantedMs = 0L; try { android.widget.Toast.makeText(a, "The list could not open.", android.widget.Toast.LENGTH_SHORT).show(); } catch (Throwable ignored) { } }
    }

    /** LeadPage.open: the list opens on top when it was asked for in the last minute (a strap may still have to connect; cleared either way). */
    static void openIfWanted(EcgPage p, NewLookActivity a) {
        long w = wantedMs, now = System.currentTimeMillis(); wantedMs = 0L;
        if (w > 0L && now >= w && now - w <= WANTED_MS) open(p, a);
    }

    static void open(EcgPage p, NewLookActivity a) {
        try {
            if (CopyB.B || CopyB.H) { openFrom(a, p); return; }
            Dialog old = showing.get(); if (old != null && old.isShowing()) old.dismiss();
            Screen s = new Screen(p, a); showing = new WeakReference<>(s.d); s.d.show(); s.tick.run();
        } catch (Throwable e) { try { a.toast("The list could not open; the rest works."); } catch (Throwable ignored) { } }
    }

    private static final class Screen {
        final EcgPage p; final NewLookActivity a; final Dialog d; final LinearLayout col; final Handler h = new Handler(Looper.getMainLooper()); int open; TextView pairA, pairB; boolean sending;
        final Runnable tick = new Runnable() { @Override public void run() {
            if (!d.isShowing()) return;
            if (a.isFinishing() || a.isDestroyed()) { try { d.dismiss(); } catch (Throwable ignored) { } return; }
            // was: paintPairs(); h.postDelayed(this, 5000L);      // 0.151.1 ASK (was)
            look1511(); RunsAskStore.refresh(a, 4000L, new Runnable() { @Override public void run() { look1511(); } }); paintPairs(); h.postDelayed(this, 5000L);      // 0.151.1 ASK
        } };

        Screen(EcgPage pg, NewLookActivity act) {
            p = pg; a = act; col = new LinearLayout(a); d = RunUi.screen(a, "One card after the other", RunsToDo.TITLE, col);
            d.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() { @Override public void onDismiss(android.content.DialogInterface x) { h.removeCallbacksAndMessages(null); } });
            // was: open = RunsToDo.nextOpen(done(a)); build();      // 0.151.1 ASK (was)
            int w1511 = wantedCard(); picked1511 = w1511 >= 0; open = picked1511 ? w1511 : RunsAsk.nextOpen(RunsAskStore.items(a)); build();      // 0.151.1 ASK
        }

        // 0.151.1 ASK begin
        private String drawn1511 = ""; private boolean picked1511;
        /** What the counts stand on: the page is drawn again only when this changes. */
        private String state1511() { StringBuilder sb = new StringBuilder(RunsAskStore.progress(a)); for (RunsAsk.Item i : RunsAskStore.items(a)) sb.append('|').append(i.held).append(i.state); RunsAsk.In in = RunsAskStore.in(a); for (RunsAsk.Step s : in.steps) sb.append('|').append(s.ms).append(s.rung).append(s.full()); return sb.toString(); }
        private void look1511() { if (!d.isShowing() || a.isFinishing() || a.isDestroyed() || state1511().equals(drawn1511)) return; if (!picked1511) open = RunsAsk.nextOpen(RunsAskStore.items(a)); build(); }
        // 0.151.1 ASK end
        private void build() {
            // was: col.removeAllViews(); pairA = null; pairB = null; boolean[] dn = done(a);      // 0.151.1 ASK (was)
            drawn1511 = state1511(); col.removeAllViews(); pairA = null; pairB = null; boolean[] dn = done(a);      // 0.151.1 ASK
            // was: col.addView(RunUi.t(a, RunsToDo.progress(dn), 14.5f, RunUi.TEAL, 600), RunUi.lp(a, -1, -2, 16));      // 0.151.1 ASK (was)
            col.addView(RunUi.t(a, RunsAskStore.progress(a), 14.5f, RunUi.TEAL, 600), RunUi.lp(a, -1, -2, 16));      // 0.151.1 ASK
            col.addView(RunUi.t(a, RunsToDo.BACK, 12.5f, RunUi.MUT, 400), RunUi.lp(a, -1, -2, 6));
            // was: for (int i = 0; i < RunsToDo.CARDS.length; i++) col.addView(card(i, dn[i]), RunUi.lp(a, -1, -2, 12));      // 0.151.1 ASK (was)
            for (int i : RunsAsk.ORDER) col.addView(card(i, dn[i]), RunUi.lp(a, -1, -2, 12));      // 0.151.1 ASK
            col.addView(RunUi.button(a, "Send today's runs", true, new Runnable() { @Override public void run() { send(); } }), RunUi.lp(a, -1, -2, 18));
            col.addView(RunUi.t(a, "Every reading of today in this copy as one zip, then the share sheet. Runs made in MG Heart B or C are sent from there: ECG tab > All readings > Send day.", 12, RunUi.MUT, 400), RunUi.lp(a, -1, -2, 8));
            col.addView(RunUi.t(a, "Research runs, not a diagnosis.", 11, RunUi.MUT, 400), RunUi.lp(a, -1, -2, 14));
        }

        private View card(final int i, final boolean isDone) {
            final RunsToDo.Card k = RunsToDo.CARDS[i]; final boolean isOpen = i == open;
            LinearLayout c = RunUi.glass(a, 20, 14); if (isOpen) c.setBackground(RunUi.round(a, HealthViews.alpha(RunUi.TEAL, 0.07f), 20, HealthViews.alpha(RunUi.TEAL, 0.5f)));
            LinearLayout hr = RunUi.hrow(a); hr.setMinimumHeight(RunUi.dp(a, 48));
            LinearLayout x = new LinearLayout(a); x.setOrientation(LinearLayout.VERTICAL);
            // was: x.addView(RunUi.t(a, (i + 1) + "   " + k.title, 17, RunUi.INK, 600)); x.addView(RunUi.t(a, k.time, 12, RunUi.MUT, 400), RunUi.lp(a, -1, -2, 4));      // 0.151.1 ASK (was)
            x.addView(RunUi.t(a, RunsAsk.place(i) + "   " + k.title + (RunsAsk.optional(k.id) ? "  ·  Optional" : ""), 17, RunUi.INK, 600)); x.addView(RunUi.t(a, (RunsAskStore.ready() ? RunsAsk.of(RunsAskStore.items(a), k.id).count() + "  ·  " : "") + k.time, 12, RunUi.MUT, 400), RunUi.lp(a, -1, -2, 4));      // 0.151.1 ASK
            hr.addView(x, new LinearLayout.LayoutParams(0, -2, 1f));
            TextView tk = RunUi.t(a, isDone ? "✓ Done" : "○ Done", 13, isDone ? RunUi.DARK : RunUi.INK, 600); tk.setGravity(Gravity.CENTER); tk.setPadding(RunUi.dp(a, 14), 0, RunUi.dp(a, 14), 0); tk.setBackground(RunUi.round(a, isDone ? RunUi.TEAL : 0x0DFFFFFF, 22, isDone ? 0 : 0x33FFFFFF));
            tk.setContentDescription(k.title + (isDone ? ", done. Double-tap to undo." : ", not done. Double-tap when done."));
            // was: tk.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { prefs(a).edit().putBoolean(RunsToDo.K_DONE + k.id, !isDone).apply(); boolean[] dn = done(a); dn[i] = !isDone; open = isDone ? i : RunsToDo.nextOpen(dn); build(); } });      // 0.151.1 ASK (was)
            tk.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { picked1511 = true; RunsAskStore.tapCard(a, k.id, isDone); open = isDone ? i : RunsAsk.nextOpen(RunsAskStore.items(a)); build(); } });      // 0.151.1 ASK
            hr.addView(tk, new LinearLayout.LayoutParams(-2, RunUi.dp(a, 44)));
            // was: hr.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { open = isOpen ? -1 : i; build(); } });      // 0.151.1 ASK (was)
            hr.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { picked1511 = true; open = isOpen ? -1 : i; build(); } });      // 0.151.1 ASK
            c.addView(hr, new LinearLayout.LayoutParams(-1, -2));
            c.addView(RunUi.t(a, k.why, 13, RunUi.INK, 400), RunUi.lp(a, -1, -2, 8));
            if (!isOpen) return c;
            c.addView(RunUi.t(a, "You need: " + k.need + ".", 12.5f, RunUi.GOLD, 500), RunUi.lp(a, -1, -2, 8));
            for (int s = 0; s < k.steps.length; s++) {
                LinearLayout r = RunUi.hrow(a); r.setGravity(Gravity.TOP);
                r.addView(RunUi.t(a, (s + 1) + ".", 13.5f, RunUi.TEAL, 600), new LinearLayout.LayoutParams(RunUi.dp(a, 22), -2)); r.addView(RunUi.t(a, k.steps[s], 13.5f, RunUi.INK, 400), new LinearLayout.LayoutParams(0, -2, 1f));
                c.addView(r, RunUi.lp(a, -1, -2, 9));
            }
            if ("ankle".equals(k.id)) {
                run(c, "Start run 1", "L1", RunsToDo.RA1); pairA = RunUi.t(a, "", 13, RunUi.GOLD, 600); c.addView(pairA, RunUi.lp(a, -1, -2, 10));
                run(c, "Start run 2", "L1", RunsToDo.RA2); run(c, "Start run 3", "L1", RunsToDo.RA3);
            } else if ("step".equals(k.id)) {
                RunsAskUi.steps(a, c, new Runnable() { @Override public void run() { if (d.isShowing()) build(); } });      // 0.151.1 ASK
                add(c, RunUi.button(a, "Start wire check", true, new Runnable() { @Override public void run() { lab('W'); } }));
                String w = ""; try { w = a.getSharedPreferences(LeadRun.PREFS, Context.MODE_PRIVATE).getString("labs_last_W", ""); } catch (Throwable ignored) { }
                c.addView(RunUi.t(a, w.isEmpty() ? "No wire check yet in this copy." : "Last wire check: " + w, 12.5f, RunUi.MUT, 400), RunUi.lp(a, -1, -2, 6));
                add(c, RunUi.button(a, "Start cell steps (strap A)", true, new Runnable() { @Override public void run() { lab('B'); } }));
                c.addView(RunUi.t(a, RunsToDo.STEP_BC, 12.5f, RunUi.INK, 400), RunUi.lp(a, -1, -2, 12)); c.addView(RunUi.t(a, RunsToDo.STEP_SWITCH, 12, RunUi.MUT, 400), RunUi.lp(a, -1, -2, 6));
            } else if ("breath".equals(k.id)) {
                run(c, "Start run 1 (breathe out)", "L1", RunsToDo.BOUT); pairB = RunUi.t(a, "", 13, RunUi.GOLD, 600); c.addView(pairB, RunUi.lp(a, -1, -2, 10));
                run(c, "Start run 2 (breathe in)", "L1", RunsToDo.BIN);
            // was: } else add(c, RunUi.button(a, "Open the 4-device evening", true, new Runnable() { @Override public void run() { d.dismiss(); LeadEveningPage.open(p, a); } }));      // 0.154.0 PADS (was)
            } else add(c, RunUi.button(a, "Open the gel-pad session", true, new Runnable() { @Override public void run() { d.dismiss(); LeadPadsPage.open(p, a); } }));      // 0.154.0 PADS
            if (pairA != null || pairB != null) paintPairs();
            return c;
        }
        private void add(LinearLayout c, View b) { c.addView(b, RunUi.lp(a, -1, -2, 12)); }
        private void run(LinearLayout c, String label, final String code, final String step) { add(c, RunUi.button(a, label, true, new Runnable() { @Override public void run() {
            if (busy()) return;
            d.dismiss(); LeadPage.startFromProcedure(p, a, code, step);
        } })); }

        private boolean busy() {
            if (p.isRunning()) { a.toast("A reading is running. It must end first."); return true; }
            if (LeadPage.flying()) { a.toast("A run is on: start the next one when it has ended."); return true; }
            return false;
        }
        /** The Scale lab's own Wire check (W) or Cell steps (B) on this ECG page; both pages close so its timer shows. */
        private void lab(char w) {
            if (busy()) return;
            if (!a.isConnected()) { a.toast("Strap A is not linked yet."); return; }
            d.dismiss(); LeadPage.close(); p.labRun(w);
        }

        private void paintPairs() {
            try {
                if (pairA == null && pairB == null) return;
                List<RunCheck.Rec> l = RunCheckLog.all(a); long now = System.currentTimeMillis();
                if (pairA != null) pair(pairA, RunCheck.lastStep(l, RunsToDo.RA1), RunCheck.lastStep(l, RunsToDo.RA2), now);
                if (pairB != null) pair(pairB, RunCheck.lastStep(l, RunsToDo.BOUT), RunCheck.lastStep(l, RunsToDo.BIN), now);
            } catch (Throwable ignored) { }
        }
        private void pair(TextView v, long one, long two, long now) { String s = RunsToDo.pairLine(one, two, now); v.setText(s); v.setVisibility(s.isEmpty() ? View.GONE : View.VISIBLE); }

        private void send() {
            if (sending) return;
            if (RunsZip.busy()) { a.toast("A send is already running."); return; }
            sending = true; a.toast("Looking for today's runs…"); final Context app = a.getApplicationContext();
            new Thread(new Runnable() { @Override public void run() {
                List<ReadingsIndex.Item> got = null;
                try {
                    List<ReadingsIndex.Item> l = new ArrayList<>(); long now = System.currentTimeMillis(), day = Math.floorDiv(now + TimeZone.getDefault().getOffset(now), 86400000L);
                    for (ReadingsIndex.Item it : ReadingsData.load(app).items) if (it.localDay == day) l.add(it);
                    got = l;
                } catch (Throwable ignored) { }
                final List<ReadingsIndex.Item> l = got;
                h.post(new Runnable() { @Override public void run() {
                    sending = false; if (!d.isShowing() || a.isFinishing() || a.isDestroyed()) return;
                    if (l == null) a.toast("Could not read today's readings."); else if (l.isEmpty()) a.toast("No reading of today in this copy yet."); else RunsZip.send(a, l);
                } });
            } }, "runs-today").start();
        }
    }
}
