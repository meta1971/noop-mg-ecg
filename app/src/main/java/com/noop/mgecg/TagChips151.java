package com.noop.mgecg;

// FILE VERSION 0.151.0 (23 Dec 2026): (TAGAFTER) the chips that set or change the tag of a saved reading with one tap (the reading's page and the press-and-hold sheet in Readings).

import android.app.Activity;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;

final class TagChips151 {
    private TagChips151() { }

    static final String[] LABEL = { "After exercise", "Sitting", "Lying", "Standing" };
    /** What is stored: the words of Reading setup (Sitting = Table; Couch counts as sitting too). */
    static final String[] STORE = { "After exercise", "Table", "Lying", "Standing" };

    /** The chip a stored tag lights, -1 = none. */
    static int chipOf(String tag) {
        String t = tag == null ? "" : tag.trim(); int at = t.indexOf("@"); if (at >= 0) t = t.substring(0, at).trim();
        if (t.isEmpty() || t.equalsIgnoreCase(ReadingTag.NO_TAG)) return -1;
        String c = Baseline.postureClass(t);
        return Baseline.AFTER_EXERCISE.equals(c) ? 0 : Baseline.SEATED.equals(c) ? 1 : Baseline.LYING.equals(c) ? 2 : Baseline.STANDING.equals(c) ? 3 : -1;
    }
    /** The tag a tap stores: the chip's own, or none when it was lit already. */
    static String next(int lit, int tapped) { return lit == tapped ? ReadingTag.NO_TAG : STORE[tapped]; }
    static String said(String stored) {
        if (ReadingTag.NO_TAG.equals(stored)) return "Tag taken off. Your usual ranges follow.";
        for (int i = 0; i < STORE.length; i++) if (STORE[i].equals(stored)) return "Tagged " + LABEL[i] + (i == 1 ? ". Your usual ranges follow." : ": kept apart from your usual sitting readings.");
        return "Tagged " + stored + ".";
    }

    /** One row of chips; after (may be null) runs on the main thread once a new tag is written. */
    static View row(final Activity a, final File dir, final long startSec, final Runnable after) {
        final LinearLayout r = new LinearLayout(a); r.setOrientation(LinearLayout.HORIZONTAL);
        final TextView[] chip = new TextView[LABEL.length]; final int[] lit = { -1 }; final boolean[] busy = { true };
        final Handler ui = new Handler(Looper.getMainLooper());
        for (int i = 0; i < LABEL.length; i++) {
            final int k = i; TextView c = new TextView(a); chip[i] = c;
            c.setText(LABEL[i]); c.setTextSize(14); c.setGravity(Gravity.CENTER); c.setMinHeight(px(a, 48)); c.setPadding(px(a, 14), 0, px(a, 14), 0);
            try { c.setTypeface(HealthViews.font(a, 500)); } catch (Throwable e) { c.setTypeface(Typeface.DEFAULT); }
            try { HealthActivity.asButton(c); } catch (Throwable ignored) { }
            c.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) {
                if (busy[0]) return;
                busy[0] = true; final String t = next(lit[0], k);
                new Thread(new Runnable() { @Override public void run() {
                    final boolean ok = ReadingTag.setLater(dir, startSec, t);
                    ui.post(new Runnable() { @Override public void run() {
                        busy[0] = false; if (a.isFinishing() || a.isDestroyed()) return;
                        if (ok) { lit[0] = chipOf(t); paint(a, chip, lit[0]); }
                        Toast.makeText(a, ok ? said(t) : "The tag could not be saved.", Toast.LENGTH_LONG).show();
                        if (ok && after != null) after.run();
                    } });
                } }, "tag-later").start();
            } });
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2); if (i > 0) p.leftMargin = px(a, 8);
            r.addView(c, p);
        }
        paint(a, chip, -1);
        new Thread(new Runnable() { @Override public void run() {
            final int now = chipOf(ReadingTag.forReading(dir, startSec));
            ui.post(new Runnable() { @Override public void run() { busy[0] = false; if (a.isFinishing() || a.isDestroyed()) return; lit[0] = now; paint(a, chip, now); } });
        } }, "tag-read").start();
        HorizontalScrollView h = new HorizontalScrollView(a); h.setHorizontalScrollBarEnabled(false); h.addView(r);
        return h;
    }

    private static void paint(Activity a, TextView[] chip, int lit) {
        for (int i = 0; i < chip.length; i++) {
            boolean on = i == lit; chip[i].setText(on ? "\u2713 " + LABEL[i] : LABEL[i]); chip[i].setTextColor(on ? 0xFF05131E : 0xFFE8EEF8);
            chip[i].setContentDescription(LABEL[i] + (on ? ", set. Double tap to take it off." : ". Double tap to tag this reading."));
            GradientDrawable g = new GradientDrawable(); g.setColor(on ? 0xFF2FA8F0 : 0xFF1A2230); g.setCornerRadius(px(a, 24)); chip[i].setBackground(g);
        }
    }
    private static int px(Activity a, float v) { return Math.round(v * a.getResources().getDisplayMetrics().density); }
}
