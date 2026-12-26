package com.noop.mgecg;

// FILE VERSION 0.155.0 (25 Dec 2026): (STRESSWHY) NEW. The line 'WHY' of StressWhy on the Stress ring's page and on the full-screen stress graph, with the small button 'I ate' (the journal's existing meal mark, now or 1 to 3
//   hours ago). The minutes and the marks are read off the main thread; nothing shows until there is something to say. Writes only that mark, and only when he picks a time.

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.database.Cursor;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.TimeZone;

final class StressWhyRow {
    private StressWhyRow() {}

    private static int dp(Context c, float v) { return Math.round(HealthViews.dp(c, v)); }

    /** An empty box that fills itself, or stays away. wide = beside the graph in landscape: the button stands at the right of the words. */
    static View build(final Activity a, final StressV3.Result r, final boolean wide) {
        final LinearLayout box = new LinearLayout(a); box.setOrientation(wide ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL); if (wide) box.setGravity(Gravity.CENTER_VERTICAL); box.setVisibility(View.GONE); if (r != null) fill(a, box, r, wide); return box;
    }

    /** The marks of [from, to] (unix s), in time order. Worker threads only. */
    static List<StressWhy.Mark> marks(Context c, long from, long to) {
        List<StressWhy.Mark> o = new ArrayList<>(); Cursor q = DayLog.db(c).rawQuery("SELECT ms, text FROM events WHERE kind = 'marker' AND ms >= ? AND ms <= ? ORDER BY ms", new String[] { String.valueOf(from * 1000L), String.valueOf(to * 1000L) });
        try { while (q.moveToNext()) if (!q.isNull(1)) o.add(new StressWhy.Mark(q.getLong(0) / 1000L, q.getString(1))); } finally { q.close(); } return o;
    }

    private static void fill(final Activity a, final LinearLayout box, final StressV3.Result r, final boolean wide) {
        final Context app = a.getApplicationContext(); final Handler ui = new Handler(Looper.getMainLooper()); final TimeZone tz = TimeZone.getDefault();
        new Thread(new Runnable() { @Override public void run() { final StressWhy.Stretch s = StressWhy.find(r, tz); if (s != null) DayLog.bg(new Runnable() { @Override public void run() {      // the long look on a thread of its own, the marks on the database's
            final long now = System.currentTimeMillis() / 1000L; List<StressWhy.Mark> m = new ArrayList<>(); try { m = marks(app, StressWhy.since(s), now); } catch (Throwable ignored) { }
            final String when = StressWhy.when(s, tz), line = StressWhy.line(s, m, tz); final boolean ask = StressWhy.ask(s, m, now);
            ui.post(new Runnable() { @Override public void run() { if (!a.isFinishing()) show(a, box, r, wide, when, line, ask); } });
        } }); } }, "stress-why").start();
    }

    private static void say(final Context app, final String s) { new Handler(Looper.getMainLooper()).post(new Runnable() { @Override public void run() { Toast.makeText(app, s, Toast.LENGTH_SHORT).show(); } }); }

    private static void show(final Activity a, final LinearLayout box, final StressV3.Result r, final boolean wide, String when, String line, boolean ask) {
        box.removeAllViews(); box.setVisibility(View.VISIBLE);
        TextView t = HeartGraph.label(a, when + ". " + line, wide ? 12 : 13, HealthViews.INK, 400); t.setLineSpacing(0, 1.2f); box.addView(t, wide ? new LinearLayout.LayoutParams(0, -2, 1f) : new LinearLayout.LayoutParams(-1, -2)); if (!ask) return;
        TextView b = HeartGraph.pill(a, StressWhy.ATE, 0x1AFFFFFF, HealthViews.INK); b.setGravity(Gravity.CENTER); b.setMinHeight(dp(a, 48)); b.setMinWidth(dp(a, 84)); b.setSingleLine(true); b.setContentDescription("I ate: put a meal in the journal"); HealthActivity.asButton(b);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2); if (wide) p.leftMargin = dp(a, 12); else p.topMargin = dp(a, 8); box.addView(b, p);
        b.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) {
            try {
                new AlertDialog.Builder(a).setTitle("When did you eat?").setNegativeButton("Cancel", null).setItems(StressWhy.WHEN, new DialogInterface.OnClickListener() { private boolean done; @Override public void onClick(DialogInterface d, int i) {
                    if (done) return; done = true; final long ms = System.currentTimeMillis() - i * 3600000L; final Context app = a.getApplicationContext();
                    DayLog.bg(new Runnable() { @Override public void run() { for (StressWhy.Mark m : marks(app, ms / 1000L - 1800L, ms / 1000L + 1800L)) if (StressWhy.sort(m.kind).equals(StressWhy.MEAL)) { say(app, "A meal is already logged at " + StressWhy.at(m.t, TimeZone.getDefault())); return; } DayLog.addEventAt(app, ms, "marker", StressWhy.MEAL); say(app, "Meal logged at " + StressWhy.at(ms / 1000L, TimeZone.getDefault())); } }); fill(a, box, r, wide);      // the same thread: the mark is there before the line is made again
                } }).show();
            } catch (Throwable ignored) { }
        } });
    }
}
