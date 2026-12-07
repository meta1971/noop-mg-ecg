package com.noop.mgecg;

// FILE VERSION 0.119.0 (6 Dec 2026): two paths. WITH A WIRE (as before: L4, then L6 at V1 to V6; badge "Needs a wire + foil") and NO WIRE, HANDS ONLY (L9 for the limb leads and lead III, then the chest pairs L12a V1 + V4,
// L12b V2 + V5, L12c V3 + V6; badge "Hands only"). The no-wire path is put together here from the packets this copy holds (HandLeads.twelve, read on a worker thread): the six limb leads of the newest L1 / L7 / L9 run
// and the Wilson V1 to V6 of the newest pair runs of the same day, one scale, with what is still missing. The wired path's Termux assembly is unchanged.
// FILE VERSION 0.99.0 (28 Nov 2026): the finish card names the real button: open each reading and tap Send (it said Full pull, which is the Today button for the newest reading).
// FILE VERSION 0.98.0 (28 Nov 2026): NEW. The 12-lead session: seven runs (L4 six leads, then L6 with the chest strap at V1 to V6) with the wearing text of each, the state of each run read from this copy's reading notes (lead_run),
// a Start button per run (opens the ECG page here and starts the shared TRI-GO start with the run tag, launch extra tri_tap), the cuff readings before and after, and what to do afterwards (Send each reading in each copy, then the
// Termux script that assembles the leads). It changes nothing on its own: the straps, the readings and the notes are the ones the Lab rows already write. Decode log 508.

import android.app.Activity;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class TwelveLeadActivity extends Activity {
    private static final int BG = HealthViews.BG, INK = HealthViews.INK, MUT = HealthViews.MUT, GOLD = HealthViews.GOLD, TEAL = HealthViews.TEAL, CARD = HealthViews.CARD, BLUE = HealthViews.BLUE;
    static final String[] STEPS = { "L4", "L6V1", "L6V2", "L6V3", "L6V4", "L6V5", "L6V6" };
    static final String[] STEPS_H = { "L9", "L12a", "L12b", "L12c" };      // 0.119.0: the no-wire path
    private LinearLayout col;
    private File dir;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        try { getWindow().setStatusBarColor(BG); getWindow().setNavigationBarColor(BG); } catch (Throwable ignored) { }
        dir = getExternalFilesDir(null);
        ScrollView sv = new ScrollView(this); sv.setBackgroundColor(BG); sv.setFillViewport(true);
        col = new LinearLayout(this); col.setOrientation(LinearLayout.VERTICAL); col.setPadding(dp(16), dp(14), dp(16), dp(28));
        sv.addView(col, new ScrollView.LayoutParams(-1, -2));
        setContentView(sv);
    }

    @Override protected void onResume() { super.onResume(); try { render(); } catch (Throwable e) { col.removeAllViews(); col.addView(text("Could not draw this screen: " + e, 13, MUT, false)); } }

    /** Pure: the latest start (unix seconds) of each lead run code found in the notes of the readings, 0 when none. */
    static long latestFor(Map<Long, Map<String, String>> notes, String code) {
        long best = 0L;
        if (notes == null) return 0L;
        for (Map.Entry<Long, Map<String, String>> e : notes.entrySet()) {
            String lr = e.getValue().get("lead_run");
            if (lr != null && lr.equals(code) && e.getKey() > best) best = e.getKey();
        }
        return best;
    }

    private void render() {
        col.removeAllViews();
        Map<Long, Map<String, String>> notes = ReadingNotes.all(dir);
        LinearLayout bar = new LinearLayout(this); bar.setOrientation(LinearLayout.HORIZONTAL); bar.setGravity(Gravity.CENTER_VERTICAL);
        TextView back = text("‹", 26, INK, true); back.setGravity(Gravity.CENTER); back.setBackground(round(CARD, 20));
        back.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { finish(); } });
        bar.addView(back, new LinearLayout.LayoutParams(dp(40), dp(40)));
        col.addView(bar, new LinearLayout.LayoutParams(-1, -2));
        col.addView(text("12-lead session", 26, INK, false), lp(10));
        col.addView(text("Three straps, seven runs of " + TriGo.lenText(TriGo.STOP_S) + " each (every copy stops by itself): six limb leads first, then the chest strap at V1 to V6 with the same two limb straps as the time anchor. Start from copy A: it starts B and C with it. Research, not a diagnosis.", 13, MUT, false), lp(6));

        col.addView(cuffCard("BEFORE", "Three cuff readings a minute apart, seated after 5 minutes' rest, cuff on the right upper arm. Type each one in as you take it."), lp(14));

        col.addView(text("WITH A WIRE  ·  " + RunNeeds.WIRE_LABEL.toUpperCase(Locale.UK), 11, GOLD, true), lp(16));      // 0.119.0
        for (final String code : STEPS) {
            LinearLayout c = card();
            boolean chest = !TriGo.site(code).isEmpty();
            c.addView(text((chest ? "Run " + (indexOf(code) + 1) + " of 7" : "Run 1 of 7").toUpperCase(Locale.UK), 10.5f, MUT, true));
            c.addView(text(TriGo.runTitle(code), 17, INK, false), lp(4));
            c.addView(text(RunNeeds.of(code).line(), 12, GOLD, true), lp(3));      // 0.119.0
            c.addView(text(TriGo.runHow(code), 12.5f, MUT, false), lp(6));
            long done = latestFor(notes, code);
            LinearLayout row = new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL); row.setGravity(Gravity.CENTER_VERTICAL);
            TextView st = text(done == 0L ? "Not done yet" : "Done " + new SimpleDateFormat("d MMM HH:mm", Locale.UK).format(new Date(done * 1000L)), 13, done == 0L ? MUT : TEAL, true);
            row.addView(st, new LinearLayout.LayoutParams(0, -2, 1f));
            TextView go = text(done == 0L ? "Start" : "Again", 15, 0xFF05131E, true); go.setGravity(Gravity.CENTER); go.setPadding(dp(22), 0, dp(22), 0); go.setBackground(round(done == 0L ? GOLD : 0xFFB8C2D0, 24));
            go.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { startRun(code); } });
            row.addView(go, new LinearLayout.LayoutParams(-2, dp(44)));
            c.addView(row, lp(10));
            col.addView(c, lp(10));
        }

        // 0.119.0: the no-wire path
        col.addView(text("NO WIRE  ·  " + RunNeeds.HANDS_LABEL.toUpperCase(Locale.UK), 11, TEAL, true), lp(18));
        col.addView(text("Four runs with fingertips only: L9 gives the six limb leads with lead III (an L1 or L7 run of the same day does too), then three runs with two chest straps each. The chest leads are worked out on this phone (Wilson) from the packets this copy holds; start every run from this copy.", 12.5f, MUT, false), lp(6));
        for (final String code : STEPS_H) {
            LinearLayout c = card();
            int k = 0; for (int i = 0; i < STEPS_H.length; i++) if (STEPS_H[i].equals(code)) k = i;
            c.addView(text(("Run " + (k + 1) + " of " + STEPS_H.length).toUpperCase(Locale.UK), 10.5f, MUT, true));
            c.addView(text(TriGo.runTitle(code), 17, INK, false), lp(4));
            c.addView(text(RunNeeds.of(code).line(), 12, TEAL, true), lp(3));
            c.addView(text(TriGo.runHow(code), 12.5f, MUT, false), lp(6));
            long done = latestFor(notes, code);
            LinearLayout row = new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL); row.setGravity(Gravity.CENTER_VERTICAL);
            row.addView(text(done == 0L ? "Not done yet" : "Done " + new SimpleDateFormat("d MMM HH:mm", Locale.UK).format(new Date(done * 1000L)), 13, done == 0L ? MUT : TEAL, true), new LinearLayout.LayoutParams(0, -2, 1f));
            TextView go = text(done == 0L ? "Start" : "Again", 15, 0xFF05131E, true); go.setGravity(Gravity.CENTER); go.setPadding(dp(22), 0, dp(22), 0); go.setBackground(round(done == 0L ? TEAL : 0xFFB8C2D0, 24));
            go.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { startRun(code); } });
            row.addView(go, new LinearLayout.LayoutParams(-2, dp(44)));
            c.addView(row, lp(10));
            col.addView(c, lp(10));
        }
        final LinearLayout asm = card();
        asm.addView(text("NO-WIRE 12 LEADS (THIS COPY'S PACKETS)", 10.5f, MUT, true));
        asm.addView(text("Putting the leads together…", 12.5f, MUT, false), lp(6));
        col.addView(asm, lp(10));
        assemble(asm);

        col.addView(cuffCard("AFTER", "Three more cuff readings, same arm, same seat."), lp(14));

        LinearLayout fin = card();
        fin.addView(text("AFTER THE RUNS", 10.5f, MUT, true));
        fin.addView(text("1. In every copy that took part, open each reading and tap Send (Today\u2019s Full pull sends the newest one).\n2. Put the MG_twelve_65.py card from the chat into Downloads.\n3. In Termux:\ntermux-wake-lock; python3 -I ~/storage/downloads/MG_twelve_65.py\nIt writes one page with the twelve leads and sends nothing anywhere.", 12.5f, INK, false), lp(6));
        col.addView(fin, lp(14));
        col.addView(text("Not run on a device in this build: the Start buttons, the other two copies starting from this one, and a chest strap staying on the skin are untested.", 11.5f, MUT, false), lp(12));
    }

    /** 0.119.0: the no-wire 12 leads, read and worked out on a worker thread, drawn into the card while this screen lives. */
    private void assemble(final LinearLayout box) {
        final File pd = LeadLink.dir(this); final java.lang.ref.WeakReference<LinearLayout> ref = new java.lang.ref.WeakReference<>(box); final android.os.Handler ui = new android.os.Handler(android.os.Looper.getMainLooper());
        new Thread(new Runnable() { @Override public void run() {
            HandLeads.Twelve t; try { t = HandLeads.twelve(LeadStore.all(pd), java.util.TimeZone.getDefault()); } catch (Throwable e) { t = null; }
            final HandLeads.Twelve o = t;
            ui.post(new Runnable() { @Override public void run() {
                LinearLayout b = ref.get(); if (b == null || isFinishing() || isDestroyed()) return;
                try {
                    while (b.getChildCount() > 1) b.removeViewAt(1);
                    if (o == null || o.leads.isEmpty()) { b.addView(text("Not yet: no chest pair run with an L1, L7 or L9 run of the same day in this copy.", 12.5f, MUT, false), lp(6)); }
                    else {
                        java.util.List<String> names = new java.util.ArrayList<>(); java.util.List<float[]> beats = new java.util.ArrayList<>(); java.util.List<Boolean> meas = new java.util.ArrayList<>();
                        for (Map.Entry<String, float[]> e : o.leads.entrySet()) { names.add(e.getKey()); beats.add(e.getValue()); meas.add("measured".equals(o.kind.get(e.getKey()))); }
                        LeadSheet.Panels pv = new LeadSheet.Panels(TwelveLeadActivity.this, names, beats, meas, o.pre);
                        b.addView(pv, new LinearLayout.LayoutParams(-1, dp(26 + 118 * ((names.size() + 2) / 3))));
                        b.addView(text("Limb leads from run " + o.refRun + ", " + HandLeads.when(o.refMs) + "; chest leads (Wilson, dotted: worked out) from the pair runs of the same day. One scale for all panels" + ScaleSetting.tag() + ".", 11.5f, MUT, false), lp(6));
                    }
                    if (o != null && !o.missing.isEmpty()) b.addView(text("Still missing: " + android.text.TextUtils.join("; ", o.missing), 12, GOLD, false), lp(6));
                    if (o != null && o.mixedRefs) b.addView(text("The pair runs used different limb runs: their chest leads sit on different time bases.", 12, GOLD, false), lp(6));
                    b.addView(text("Research display from wrist straps, not a 12-lead ECG and not a diagnosis.", 11.5f, MUT, false), lp(8));
                } catch (Throwable e) { try { b.addView(text("Could not draw the leads: " + e, 12, MUT, false), lp(6)); } catch (Throwable ignored) { } }
            } });
        } }, "twelve-nowire").start();
    }

    private int indexOf(String code) { for (int i = 0; i < STEPS.length; i++) if (STEPS[i].equals(code)) return i; return 0; }

    private void startRun(String code) {
        try {
            Intent i = new Intent(this, MainActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
            i.putExtra("stay", true).putExtra("tri_tap", code);
            startActivity(i);
        } catch (Throwable e) { android.widget.Toast.makeText(this, "Could not open the ECG page: " + e, android.widget.Toast.LENGTH_LONG).show(); }
    }

    private View cuffCard(String label, String how) {
        LinearLayout c = card();
        c.addView(text(label + "  ·  BLOOD PRESSURE", 10.5f, MUT, true));
        c.addView(text(how, 12.5f, MUT, false), lp(6));
        List<BpCapture.Cap> caps = BpCapture.load(dir);
        BpLog.Sitting s = BpLog.sitting(caps);
        String line;
        if (s.n == 0) line = "No cuff reading saved yet.";
        else line = "Last sitting: " + s.n + (s.n == 1 ? " reading" : " readings") + ", median " + BpLog.pair(s.sys, s.dia) + (s.pulse > 0 ? ", pulse " + Math.round(s.pulse) : "") + ", at " + new SimpleDateFormat("HH:mm", Locale.UK).format(new Date(s.lastMs)) + ".";
        c.addView(text(line, 13.5f, INK, true), lp(8));
        TextView add = text("Cuff reading", 14, INK, true); add.setGravity(Gravity.CENTER); add.setBackground(round(0x14FFFFFF, 24));
        add.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { BpCapture.show(TwelveLeadActivity.this, new Runnable() { @Override public void run() { try { render(); } catch (Throwable ignored) { } } }, "12-lead session"); } });
        c.addView(add, lpH(44, 10));
        c.addView(text("Cuff log only. Nothing is estimated from the strap.", 11.5f, MUT, false), lp(6));
        return c;
    }

    private LinearLayout card() {
        LinearLayout c = new LinearLayout(this); c.setOrientation(LinearLayout.VERTICAL); c.setPadding(dp(16), dp(14), dp(16), dp(14)); c.setBackground(round(CARD, 18));
        return c;
    }

    private TextView text(String s, float sp, int color, boolean bold) {
        TextView t = new TextView(this); t.setText(s); t.setTextSize(sp); t.setTextColor(color);
        if (bold) t.setTypeface(t.getTypeface(), android.graphics.Typeface.BOLD);
        t.setLineSpacing(0, 1.12f);
        return t;
    }

    private GradientDrawable round(int color, float rDp) { GradientDrawable g = new GradientDrawable(); g.setColor(color); g.setCornerRadius(dp(rDp)); return g; }
    private int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }
    private LinearLayout.LayoutParams lp(float topDp) { LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2); p.topMargin = dp(topDp); return p; }
    private LinearLayout.LayoutParams lpH(float hDp, float topDp) { LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(hDp)); p.topMargin = dp(topDp); return p; }
}
