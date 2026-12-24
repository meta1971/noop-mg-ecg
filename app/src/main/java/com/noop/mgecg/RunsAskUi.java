package com.noop.mgecg;

// FILE VERSION 0.151.1 (23 Dec 2026): (ASK) the views of 'the run that is missing': the box of the Lead runs card and page, the rungs of the step test and the one question 'which rung was that?', and the one
//   quiet line on Today (RunsAsk.today says when). Views and small notes only; no strap command, no notification.

import android.app.Activity;
import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

final class RunsAskUi {
    private RunsAskUi() { }

    // ------------------------------------------------------------------ the box on the Lead runs card and page
    static final class Box {
        final Activity a; final TextView cap, go; private String card = "";
        Box(Activity act, final EcgPage p, int color) {
            a = act; cap = RunUi.caps(a, RunsAsk.HEAD, color);
            go = RunUi.button(a, RunsAsk.BUTTON, true, new Runnable() { @Override public void run() { RunsToDoPage.openAt(a, p, card); } }); go.setVisibility(View.GONE);
        }
        /** Main thread, memory and preferences only. set = he is in the middle of a set: its next run stands there, nothing is asked. */
        void paint(boolean set, TextView name, TextView why) {
            if (set) { cap.setText("YOUR SET"); go.setVisibility(View.GONE); return; }
            if (!RunsAskStore.ready()) { cap.setText(RunsAsk.HEAD); name.setText(RunsAsk.LOOKING); why.setText(""); go.setVisibility(View.GONE); return; }
            List<RunsAsk.Item> l = RunsAskStore.items(a); RunsAsk.Item n = RunsAsk.next(l);
            if (n == null) { cap.setText(RunsAsk.NOTHING_HEAD); name.setText(RunsAsk.NOTHING); String s = RunsAsk.progress(l); why.setText(s.substring(RunsAsk.NOTHING.length()).trim()); go.setVisibility(View.GONE); return; }
            card = n.id; cap.setText(RunsAsk.HEAD); name.setText(n.name + "  ·  " + n.count()); why.setText(n.why); go.setVisibility(View.VISIBLE);
        }
    }

    // ------------------------------------------------------------------ the step test in Runs to do
    private static TextView chip(Context c, String s, boolean on, final Runnable go) {
        TextView x = RunUi.t(c, s, 13, on ? RunUi.DARK : RunUi.INK, 600); x.setGravity(Gravity.CENTER); x.setMinHeight(RunUi.dp(c, 48)); x.setBackground(RunUi.round(c, on ? RunUi.TEAL : 0x0DFFFFFF, 18, on ? 0 : 0x33FFFFFF));
        x.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { try { go.run(); } catch (Throwable ignored) { } } }); return x;
    }
    private static LinearLayout chips(LinearLayout into, int i, int perRow, LinearLayout row, TextView chip) {
        Context c = into.getContext(); if (i % perRow == 0) { row = RunUi.hrow(c); into.addView(row, RunUi.lp(c, -1, -2, 8)); }
        LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(0, -2, 1f); if (i % perRow > 0) l.leftMargin = RunUi.dp(c, 6); row.addView(chip, l); return row;
    }

    /** The seven rungs with their ticks, then the runs that still need one answer or were too short. again = draw the page again. */
    static void steps(final Activity a, LinearLayout c, final Runnable again) {
        RunsAsk.In in = RunsAskStore.in(a); LinearLayout row = null;
        c.addView(RunUi.t(a, "Runs held. Strap A ticks by itself. Tap B and C yourself when they are done.", 12.5f, RunUi.MUT, 400), RunUi.lp(a, -1, -2, 14));
        for (int i = 0; i < RunsAsk.RUNGS.length; i++) {
            final String id = RunsAsk.RUNGS[i]; boolean on = RunsAsk.rungHeld(in, id);
            TextView x = chip(a, (on ? "✓ " : "") + RunsAsk.rungName(id), on, new Runnable() { @Override public void run() { RunsAskStore.tapRung(a, id); again.run(); } });
            x.setContentDescription(RunsAsk.rungLong(id) + (i >= RunsAsk.RUNGS_WANTED ? ", optional" : "") + (on ? ", done. Double-tap to undo." : ", not done. Double-tap when done."));
            row = chips(c, i, 4, row, x);
        }
        c.addView(RunUi.t(a, "A 100 dry is optional.", 12, RunUi.MUT, 400), RunUi.lp(a, -1, -2, 6));
        long from = in.from("step"); int n = 0; RunsAsk.Step last = in.steps.isEmpty() ? null : in.steps.get(in.steps.size() - 1);
        for (int k = in.steps.size() - 1; k >= 0 && n < 6; k--) {
            final RunsAsk.Step s = in.steps.get(k); if (s.ms <= from || !s.full() || !s.rung.isEmpty()) continue; n++;
            c.addView(RunUi.t(a, "The run of " + when(s.ms) + ": which rung was that?", 13.5f, RunUi.GOLD, 600), RunUi.lp(a, -1, -2, 14));
            rungPick(a, c, a.getExternalFilesDir(null), s.ms / 1000L, new Runnable() { @Override public void run() { RunsAskStore.refresh(a, 0L, again); } });
        }
        if (last != null && last.ms > from && !last.full()) c.addView(RunUi.t(a, last.seconds == 0 ? "The run of " + when(last.ms) + " left no live record. It does not count." : "The run of " + when(last.ms) + " did not record all six switches. It does not count.", 12.5f, RunUi.GOLD, 500), RunUi.lp(a, -1, -2, 12));
    }
    private static String when(long ms) { return new SimpleDateFormat("d MMM, HH:mm", Locale.UK).format(new Date(ms)); }

    /** One tap: the rung goes into that reading's notes, so the Full pull carries it. */
    private static void rungPick(final Activity a, LinearLayout c, final File dir, final long startSec, final Runnable then) {
        final String[] id = { "A100", "A200", "A300", "A400", "ADRY", RunsAsk.RUNG_NONE }, name = { "100", "200", "300", "400", "100 dry", "None of these" }; final TextView[] x = new TextView[id.length]; LinearLayout row = null;
        for (int i = 0; i < id.length; i++) {
            final int k = i; x[i] = chip(a, name[i], false, new Runnable() { @Override public void run() {
                for (int j = 0; j < x.length; j++) { x[j].setTextColor(j == k ? RunUi.DARK : RunUi.INK); x[j].setBackground(RunUi.round(a, j == k ? RunUi.TEAL : 0x0DFFFFFF, 18, j == k ? 0 : 0x33FFFFFF)); }
                new Thread(new Runnable() { @Override public void run() { ReadingNotes.put(dir, startSec, RunsAsk.N_RUNG, id[k]); a.runOnUiThread(new Runnable() { @Override public void run() { if (!a.isFinishing() && !a.isDestroyed()) try { then.run(); } catch (Throwable ignored) { } } }); } }, "kit1-rung").start();
            } });
            x[i].setContentDescription(i < 5 ? RunsAsk.rungLong(id[i]) : "None of these. This was no run of the step test."); row = chips(c, i, 4, row, x[i]);
        }
    }

    /** The cell steps have ended (SimLabSheet.finished): the length of the live record goes into the notes, and the form asks for the rung. Copies B and C only say where to tick. */
    static void stepForm(final Activity a, LinearLayout box, final long startSec, final File dir) {
        try {
            if (CopyB.H) return;
            if (CopyB.B) { box.addView(RunUi.t(a, "Is this the step test? Then tap " + (CopyB.C ? "C 100" : "B 100") + " in MG Heart: ECG tab, Lead runs, Runs to do, Step test.", 13.5f, RunUi.GOLD, 600), RunUi.lp(a, -1, -2, 0)); return; }
            final Context app = a.getApplicationContext();
            new Thread(new Runnable() { @Override public void run() {
                try {
                    File bin = null; for (int i = 0; i < 10 && bin == null; i++) { bin = ProReportMaker.findBin(dir, startSec); if (bin == null) Thread.sleep(500L); }
                    int s = bin == null ? 0 : SpectrumBlock.r16(java.nio.file.Files.readAllBytes(bin.toPath())).size();      // one frame is one second
                    ReadingNotes.put(dir, startSec, RunsAsk.N_SECONDS, String.valueOf(s)); RunsAskStore.load(app);
                } catch (Throwable ignored) { }
            } }, "kit1-length").start();
            box.addView(RunUi.t(a, "Step test: which rung was that?", 14.5f, RunUi.GOLD, 600));
            rungPick(a, box, dir, startSec, new Runnable() { @Override public void run() { RunsAskStore.refresh(app, 0L, null); } });
            box.addView(RunUi.t(a, "That is all the list needs. The numbers below can wait: close with Done.", 12.5f, RunUi.MUT, 400), RunUi.lp(a, -1, -2, 8)); box.addView(new View(a), RunUi.lp(a, -1, RunUi.dp(a, 1), 14));
        } catch (Throwable ignored) { }
    }

    // ------------------------------------------------------------------ Today
    /** One line at the place where it is called; nothing when there is nothing to ask, it was shown today, or two other small cards are up. */
    static void today(final Activity a, LinearLayout col) {
        if (!RunsAskStore.here()) return;
        long now = System.currentTimeMillis(); int others = 0; TimeZone tz = TimeZone.getDefault();
        try { if (MorningFeel.due(now, MorningFeel.lastNotedMs(a), MorningFeel.dismissedMs(a), tz)) others++; } catch (Throwable ignored) { }
        try { GuessModel.Book b = GuessStore.book; if (b != null && GuessModel.cardFor(b, now, GuessStore.seen(a), tz) != null) others++; } catch (Throwable ignored) { }
        if (!UxKit.research(a) && FollowerLink.installedVersion(a, TriGo.PKGS[1]) == null && FollowerLink.installedVersion(a, TriGo.PKGS[2]) == null) return;      // as the Lead runs card: no other copy, no lead runs
        if (!may(a, others)) return;
        final FrameLayout hold = new FrameLayout(a); hold.setVisibility(View.GONE); col.addView(hold, RunUi.lp(a, -1, -2, 12)); final int n = others;
        if (RunsAskStore.ready()) fill(a, hold);
        RunsAskStore.refresh(a, 30000L, new Runnable() { @Override public void run() { if (a.isFinishing() || a.isDestroyed() || !hold.isAttachedToWindow() || !may(a, n)) return; fill(a, hold); } });
    }
    private static boolean may(Activity a, int others) {
        android.content.SharedPreferences p = RunsAskStore.prefs(a); EcgPage e = EcgPage.current; boolean run = false; try { run = e != null && e.isRunning(); } catch (Throwable ignored) { }
        return RunsAsk.today(System.currentTimeMillis(), TimeZone.getDefault(), UxKit.sp(a).getBoolean(RunsAsk.KEY, true), run, NewLookActivity.lastReadingEndMs, p.getLong(RunsAskStore.K_SHOWN, 0L), p.getLong(RunsAskStore.K_HIDE, 0L), others);
    }
    private static void fill(final Activity a, final FrameLayout hold) {
        final RunsAsk.Item it = RunsAsk.next(RunsAskStore.items(a)); hold.removeAllViews(); if (it == null) { hold.setVisibility(View.GONE); return; }
        LinearLayout c = RunUi.glass(a, 16, 14); c.setPadding(RunUi.dp(a, 14), RunUi.dp(a, 12), RunUi.dp(a, 14), RunUi.dp(a, 2));
        c.addView(RunUi.t(a, RunsAsk.todayLine(it), 13.5f, RunUi.INK, 400));
        LinearLayout r = RunUi.hrow(a);
        r.addView(word(a, "Open", RunUi.BLUE, new Runnable() { @Override public void run() { hide(a, hold, 1); RunsToDoPage.openAt(a, null, it.id); } }));
        r.addView(word(a, "Not today", RunUi.MUT, new Runnable() { @Override public void run() { hide(a, hold, 1); } }));
        r.addView(word(a, "Not this week", RunUi.MUT, new Runnable() { @Override public void run() { hide(a, hold, 7); } }));
        c.addView(r); hold.addView(c, new FrameLayout.LayoutParams(-1, -2)); hold.setVisibility(View.VISIBLE);
        hold.postDelayed(new Runnable() { @Override public void run() {      // it counts as today's showing only once it was really on the screen
            if (!hold.isAttachedToWindow() || hold.getVisibility() != View.VISIBLE) return;
            if (!hold.hasWindowFocus() || !hold.getGlobalVisibleRect(new android.graphics.Rect())) { hold.postDelayed(this, 1500L); return; }
            android.content.SharedPreferences p = RunsAskStore.prefs(a); long now = System.currentTimeMillis(); if (!LeadNext.sameDay(p.getLong(RunsAskStore.K_SHOWN, 0L), now, TimeZone.getDefault())) p.edit().putLong(RunsAskStore.K_SHOWN, now).apply();
        } }, 1500L);
    }
    private static TextView word(Activity a, String s, int color, final Runnable go) {
        TextView x = RunUi.t(a, s, 13.5f, color, 600); x.setGravity(Gravity.CENTER_VERTICAL); x.setMinHeight(RunUi.dp(a, 48)); x.setMinWidth(RunUi.dp(a, 48)); x.setPadding(0, 0, RunUi.dp(a, 24), 0); x.setSingleLine(true);
        x.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { try { go.run(); } catch (Throwable ignored) { } } }); HealthActivity.asButton(x); return x;
    }
    private static void hide(Activity a, View hold, int days) { hold.setVisibility(View.GONE); RunsAskStore.prefs(a).edit().putLong(RunsAskStore.K_HIDE, RunsAsk.dayStart(System.currentTimeMillis(), TimeZone.getDefault(), days)).apply(); }
}
