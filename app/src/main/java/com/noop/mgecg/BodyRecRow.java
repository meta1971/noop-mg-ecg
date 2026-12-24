package com.noop.mgecg;

// FILE VERSION 0.153.0 (24 Dec 2026): (BODYFIX) 'Try B again' stands on its own line; no work while the page is not on the screen.
// FILE VERSION 0.153.0 (24 Dec 2026): (BODYREC) NEW. The slim row 'Record my movements' on Today (copy A): RECORD opens a small dialog (what is on, how long), then the row says who records, how long it still runs and what is
//   missing, with Mark, Change, STOP and 'Try B again'. Mark: one tap on what he did, one tap on when. Everything is done by BodyRec / BodyMarks. NOT RUN ON A DEVICE.

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;

final class BodyRecRow {
    private BodyRecRow() { }

    private static final long TICK_MS = 3000L, ASK_MS = 30000L;
    private static long askedMs, touchMs;
    private static int dp(Context c, float v) { return Math.round(HealthViews.dp(c, v)); }
    private static void say(Context c, String s) { try { Toast.makeText(c, s, Toast.LENGTH_LONG).show(); } catch (Throwable ignored) { } }

    /** The row; null outside copy A. */
    static View build(final Activity a) {
        if (!BodyRec.copyA()) return null; BodyRec.init(a);
        final LinearLayout box = new LinearLayout(a); box.setOrientation(LinearLayout.VERTICAL); box.setBackground(HealthViews.glass(a, 18)); box.setPadding(dp(a, 14), dp(a, 8), dp(a, 8), dp(a, 8));
        TextView name = HeartGraph.label(a, BodyRecRule.NAME, 14, HealthViews.INK, 600); final TextView st = HeartGraph.label(a, "", 12.5f, HealthViews.MUT, 400); st.setLineSpacing(0, 1.15f);
        box.addView(name, new LinearLayout.LayoutParams(-1, -2)); box.addView(st, HeartGraph.lp(a, -1, -2, 2));
        final LinearLayout bar = new LinearLayout(a); bar.setOrientation(LinearLayout.VERTICAL); box.addView(bar, HeartGraph.lp(a, -1, -2, 6));
        final Handler h = new Handler(Looper.getMainLooper());
        final Runnable tick = new Runnable() { @Override public void run() { if (!box.isAttachedToWindow()) return; if (box.getWindowVisibility() == View.VISIBLE) show(a, st, bar);      // left or screen off: nothing is asked and nothing drawn
            h.postDelayed(this, TICK_MS); } };
        box.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(View v) { h.removeCallbacks(tick); h.post(tick); }
            @Override public void onViewDetachedFromWindow(View v) { h.removeCallbacks(tick); }
        });
        show(a, st, bar);
        return box;
    }

    private static void show(final Activity a, final TextView st, final LinearLayout bar) {
        try {
            long now = System.currentTimeMillis(); boolean on = BodyRec.active(now); String text = BodyRecRule.IDLE, buttons = "RECORD,Mark"; int col = HealthViews.MUT;
            if (on) {
                if (now - askedMs > ASK_MS || now < askedMs) { askedMs = now; BodyRec.check(a); BodyRec.ask(); }
                String w = BodyRec.wear(); Map<String, BodyRecRule.Dev> d = BodyRec.devs(); text = BodyRecRule.text(w, d, now, BodyRec.until()); String again = BodyRecRule.retry(w, d, now);
                buttons = "Mark,Change,STOP" + (again.isEmpty() ? "" : "," + again); col = !again.isEmpty() || !text.startsWith("Recording") ? HealthViews.GOLD : HealthViews.TEAL;
            }
            if (!text.contentEquals(st.getText())) st.setText(text); st.setTextColor(col);
            if (buttons.equals(bar.getTag())) return; bar.setTag(buttons); bar.removeAllViews(); final LinearLayout line = new LinearLayout(a); bar.addView(line, new LinearLayout.LayoutParams(-1, -2));
            for (final String b : buttons.split(",")) {
                final boolean retry = b.length() == 1; boolean main = b.equals("RECORD") || b.equals("Mark") && on;
                TextView t = HeartGraph.pill(a, retry ? b.equals("H") ? "Try the belt again" : "Try " + b + " again" : b, main ? HealthViews.BLUE : 0x1AFFFFFF, main ? 0xFF05131E : HealthViews.INK); t.setGravity(Gravity.CENTER); t.setMinHeight(dp(a, 48)); t.setPadding(dp(a, 6), 0, dp(a, 6), 0); HealthActivity.asButton(t);
                if (b.equals("STOP")) t.setContentDescription("Stop recording my movements"); if (b.equals("Mark")) t.setContentDescription("Mark what I did");
                if (retry) { LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2); lp.rightMargin = lp.topMargin = dp(a, 6); bar.addView(t, lp); }      // a line of its own: four in a row broke 'Change' in two at larger text on a 360 dp screen
                else { LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f); lp.rightMargin = dp(a, 6); line.addView(t, lp); }
                t.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) {
                    long n = System.currentTimeMillis(); if (n >= touchMs && n - touchMs < 700L) return; touchMs = n;
                    try {
                        if (retry) { if (b.equals("H") && !H10Control.essentialMissing(a).isEmpty()) a.requestPermissions(PolarH10.missingPermissions(a), H10Panel.PERM_REQ); else BodyRec.retry(b); }
                        else if (b.equals("Mark")) mark(a); else if (b.equals("STOP")) stop(a, st, bar); else choose(a, st, bar);
                        show(a, st, bar);
                    } catch (Throwable e) { say(a, "That did not work (" + e.getClass().getSimpleName() + ")."); }
                } });
            }
        } catch (Throwable ignored) { }
    }

    private static void stop(final Activity a, final TextView st, final LinearLayout bar) {
        new AlertDialog.Builder(a).setTitle("Stop recording?").setMessage("What was recorded is kept.").setNegativeButton("Go on recording", null)
                .setPositiveButton("Stop", new DialogInterface.OnClickListener() { @Override public void onClick(DialogInterface d, int i) { BodyRec.stopAll(); show(a, st, bar); } }).show();
    }

    // ------------------------------------------------------------------ what is on, how long
    private static final String[] WHERE = { "A, left wrist", "B, right wrist", "C, left ankle", "Chest belt (H10)" };

    private static void choose(final Activity a, final TextView st, final LinearLayout bar) {
        final long now = System.currentTimeMillis(); final boolean on = BodyRec.active(now); final String last = on ? BodyRec.wear() : BodyRec.remembered();
        if (!on && BodyLinkRule.night(java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY))) { say(a, BodyLinkRule.W_NIGHT); return; }
        BodyRec.wrist.clear(); BodyRec.ask();
        final LinearLayout c = new LinearLayout(a); c.setOrientation(LinearLayout.VERTICAL); c.setPadding(dp(a, 20), dp(a, 8), dp(a, 20), 0);
        final CheckBox[] cb = new CheckBox[4]; final boolean[] his = new boolean[4], ours = { false };
        for (int i = 0; i < 4; i++) {
            final int k = i; final String l = BodyRecRule.ORDER.substring(i, i + 1); if (i < 3 && !BodyRec.installed(l)) continue;
            CheckBox b = new CheckBox(a); b.setText(WHERE[i]); b.setTextSize(15); b.setMinHeight(dp(a, 48)); cb[i] = b; c.addView(b, new LinearLayout.LayoutParams(-1, -2));
            b.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { @Override public void onCheckedChanged(CompoundButton v, boolean x) { if (!ours[0]) his[k] = true; } });
        }
        final RadioGroup g = new RadioGroup(a); final int[] ids = new int[3];
        if (!on) {
            TextView t = new TextView(a); t.setText("How long"); t.setTextSize(13); t.setPadding(0, dp(a, 10), 0, 0); c.addView(t);
            for (int i = 0; i < 3; i++) { RadioButton r = new RadioButton(a); ids[i] = View.generateViewId(); r.setId(ids[i]); long u = BodyRecRule.until(now, BodyRecRule.LENGTHS[i], TimeZone.getDefault()); r.setText(BodyRecRule.LENGTH_WORDS[i] + (u < now + BodyRecRule.LENGTHS[i] * 60000L ? ", but it stops at 23:00" : "")); r.setTextSize(15); r.setMinHeight(dp(a, 48)); g.addView(r); }
            g.check(ids[1]); c.addView(g);
        }
        TextView n = new TextView(a); n.setText((on ? "Only what you change is started or stopped. The end stays the same.\n\n" : "") + BodyRecRule.RULES + "\n\n" + BodyRecRule.COST); n.setTextSize(12.5f); n.setPadding(0, dp(a, 10), 0, dp(a, 8)); c.addView(n);
        ScrollView s = new ScrollView(a); s.addView(c);
        final AlertDialog d = new AlertDialog.Builder(a).setTitle(on ? "What is recorded" : "What are you wearing?").setView(s).setNegativeButton("Cancel", null)
                .setPositiveButton(on ? "Change" : "START", new DialogInterface.OnClickListener() { @Override public void onClick(DialogInterface x, int w) {
                    try {
                        StringBuilder b = new StringBuilder(); for (int i = 0; i < 4; i++) if (cb[i] != null && cb[i].isChecked()) b.append(BodyRecRule.ORDER.charAt(i));
                        if (b.length() == 0) { if (!on) { say(a, "Tick at least one."); return; } }
                        int min = 60; for (int i = 0; i < 3; i++) if (!on && g.getCheckedRadioButtonId() == ids[i]) min = BodyRecRule.LENGTHS[i];
                        long t = System.currentTimeMillis(); if (on && !BodyRec.active(t)) { say(a, "The recording has just ended. Tap RECORD for a new one."); show(a, st, bar); return; }
                        if (b.indexOf("H") >= 0 && !PolarH10.wanted && !H10Control.essentialMissing(a).isEmpty()) a.requestPermissions(PolarH10.missingPermissions(a), H10Panel.PERM_REQ);
                        BodyRec.start(b.toString(), min); askedMs = t; show(a, st, bar);
                    } catch (Throwable e) { say(a, "It could not be started (" + e.getClass().getSimpleName() + ")."); }
                } }).create();
        final Handler h = new Handler(Looper.getMainLooper());
        final Runnable fill = new Runnable() { int k; @Override public void run() {      // the copies answer within a second or two; what he has touched stays as he left it
            if (k > 0 && !d.isShowing()) return; String w = on ? last : BodyRecRule.preselect(last, BodyRec.wrist, PolarH10.wanted); ours[0] = true;
            for (int i = 0; i < 4; i++) if (cb[i] != null) { String l = BodyRecRule.ORDER.substring(i, i + 1), q = BodyRec.wrist.get(l); if (!his[i]) cb[i].setChecked(w.contains(l)); cb[i].setText(WHERE[i] + (i == 3 ? PolarH10.wanted ? ", on now" : "" : "worn".equals(q) ? ", worn now" : "off".equals(q) ? ", not connected" : "")); }
            ours[0] = false; if (k++ < 16) h.postDelayed(this, 500L);
        } };
        fill.run(); d.show();
    }

    // ------------------------------------------------------------------ marks
    private interface Pick { void at(int i); }
    private static void list(Activity a, String title, List<String> rows, final Pick p) {
        LinearLayout c = new LinearLayout(a); c.setOrientation(LinearLayout.VERTICAL); c.setPadding(dp(a, 8), dp(a, 4), dp(a, 8), dp(a, 4)); ScrollView s = new ScrollView(a); s.addView(c);
        final AlertDialog d = new AlertDialog.Builder(a).setTitle(title).setView(s).setNegativeButton("Cancel", null).create();
        for (int i = 0; i < rows.size(); i++) {
            final int k = i; TextView t = new TextView(a); t.setText(rows.get(i)); t.setTextSize(17); t.setGravity(Gravity.CENTER_VERTICAL); t.setMinHeight(dp(a, 56)); t.setPadding(dp(a, 16), dp(a, 4), dp(a, 16), dp(a, 4)); HealthActivity.asButton(t);
            t.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { d.dismiss(); try { p.at(k); } catch (Throwable ignored) { } } }); c.addView(t, new LinearLayout.LayoutParams(-1, -2));
        }
        d.show();
    }

    private static void mark(final Activity a) {
        final List<BodyMarks.Mark> m = BodyRec.marks(); final BodyMarks.Mark open = BodyMarks.open(m), last = BodyMarks.last(m); final List<String> rows = new ArrayList<String>();
        if (open != null) rows.add("Ended now: " + open.name); final int first = rows.size(); for (String n : BodyMarks.NAMES) rows.add(n); rows.add("Other: type it"); final int undo = last == null ? -1 : rows.size(); if (last != null) rows.add("Undo last: " + last.name + (BodyMarks.START.equals(last.kind) ? " (started)" : BodyMarks.END.equals(last.kind) ? " (ended)" : ""));
        list(a, "What did you do?", rows, new Pick() { @Override public void at(int i) {
            if (i < first) put(a, open.name, BodyMarks.END, open.id, 0);
            else if (i == undo) say(a, BodyRec.mark(last.name, BodyMarks.UNDO, last.id, 0) == null ? "Not saved. Try again." : "Taken back: " + last.name);
            else if (i == first + BodyMarks.NAMES.length) type(a); else when(a, BodyMarks.NAMES[i - first]);
        } });
    }
    private static void type(final Activity a) {
        final EditText e = new EditText(a); e.setHint("What did you do?"); e.setSingleLine(true); e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES); LinearLayout c = new LinearLayout(a); c.setPadding(dp(a, 20), dp(a, 8), dp(a, 20), 0); c.addView(e, new LinearLayout.LayoutParams(-1, -2));
        new AlertDialog.Builder(a).setTitle("Other").setView(c).setNegativeButton("Cancel", null).setPositiveButton("Next", new DialogInterface.OnClickListener() { @Override public void onClick(DialogInterface d, int i) { String s = BodyMarks.clean(e.getText().toString()); if (!s.isEmpty()) when(a, s); } }).show();
    }
    private static void when(final Activity a, final String name) {
        final List<String> rows = new ArrayList<String>(); rows.add("Just now"); rows.add("5 minutes ago"); rows.add("10 minutes ago"); rows.add("Started now, I say when it ends");
        list(a, name + ": when?", rows, new Pick() { @Override public void at(int i) { put(a, name, i == 3 ? BodyMarks.START : BodyMarks.ONCE, 0L, i == 1 ? 5 : i == 2 ? 10 : 0); } });
    }
    private static void put(Activity a, String name, String kind, long ref, int ago) {
        BodyMarks.Mark k = BodyRec.mark(name, kind, ref, ago); say(a, k == null ? "Not saved. Try again." : BodyMarks.START.equals(kind) ? "Started: " + name + ". Tap Mark when it ends." : BodyMarks.END.equals(kind) ? "Ended: " + name : "Marked: " + name);
    }
}
