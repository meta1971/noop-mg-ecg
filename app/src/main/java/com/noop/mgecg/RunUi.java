package com.noop.mgecg;

// FILE VERSION 0.151.0 (23 Dec 2026): (TESTLIST, COMPARE) the look the two new lead-run screens share with the Lead runs page and the 4-device evening: a full-screen dark dialog with a back button and a
//   title, glass cards, round buttons. Views only.

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

final class RunUi {
    private RunUi() { }

    static final int INK = HealthViews.INK, MUT = HealthViews.MUT, BLUE = HealthViews.BLUE, GOLD = HealthViews.GOLD, TEAL = HealthViews.TEAL, ROSE = HealthViews.ROSE, DARK = 0xFF05131E;

    static int dp(Context c, float v) { return Math.round(HealthViews.dp(c, v)); }
    static TextView t(Context c, String s, float sp, int color, int weight) { TextView x = HeartGraph.label(c, s, sp, color, weight); x.setIncludeFontPadding(false); x.setLineSpacing(0, 1.2f); return x; }
    static LinearLayout.LayoutParams lp(Context c, int w, int h, float top) { return HeartGraph.lp(c, w, h, top); }
    static LinearLayout glass(Context c, float r, int pad) { LinearLayout l = new LinearLayout(c); l.setOrientation(LinearLayout.VERTICAL); l.setBackground(HealthViews.glass(c, r)); l.setPadding(dp(c, pad), dp(c, pad), dp(c, pad), dp(c, pad)); return l; }
    static LinearLayout hrow(Context c) { LinearLayout r = new LinearLayout(c); r.setOrientation(LinearLayout.HORIZONTAL); r.setGravity(Gravity.CENTER_VERTICAL); return r; }
    static GradientDrawable round(Context c, int fill, float r, int stroke) { GradientDrawable g = new GradientDrawable(); g.setColor(fill); g.setCornerRadius(HealthViews.dp(c, r)); if (stroke != 0) g.setStroke(Math.max(1, dp(c, 1)), stroke); return g; }
    static TextView caps(Context c, String s, int color) { TextView x = t(c, s, 11, color, 600); x.setLetterSpacing(0.12f); return x; }
    static TextView button(Context c, String s, boolean strong, final Runnable go) {
        TextView x = t(c, s, 14, strong ? DARK : INK, 600); x.setGravity(Gravity.CENTER); x.setPadding(dp(c, 16), dp(c, 8), dp(c, 16), dp(c, 8)); x.setMinHeight(dp(c, 48)); x.setMinimumHeight(dp(c, 48));
        x.setBackground(round(c, strong ? GOLD : 0x14FFFFFF, 24, 0)); x.setContentDescription(s);
        x.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { try { go.run(); } catch (Throwable ignored) { } } });
        return x;
    }

    /** The full-screen dialog with its header; col receives the content. */
    static Dialog screen(Activity a, String over, String title, LinearLayout col) {
        final Dialog d = new Dialog(a); d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        FrameLayout root = new FrameLayout(a); root.setBackgroundColor(HealthViews.BG);
        try { root.addView(new HealthActivity.GlowBg(a), new FrameLayout.LayoutParams(-1, -1)); } catch (Throwable ignored) { }
        ScrollView sv = new ScrollView(a); sv.setVerticalScrollBarEnabled(false);
        LinearLayout page = new LinearLayout(a); page.setOrientation(LinearLayout.VERTICAL); page.setPadding(dp(a, 18), dp(a, 28), dp(a, 18), dp(a, 60));
        LinearLayout head = hrow(a); head.setGravity(Gravity.TOP);
        TextView back = t(a, "‹", 28, INK, 300); back.setGravity(Gravity.CENTER); back.setBackground(HealthViews.glass(a, 20)); back.setContentDescription("Back");
        back.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { d.dismiss(); } });
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(dp(a, 48), dp(a, 48)); bp.rightMargin = dp(a, 12); head.addView(back, bp);
        LinearLayout tl = new LinearLayout(a); tl.setOrientation(LinearLayout.VERTICAL);
        tl.addView(t(a, over, 13, MUT, 400)); TextView tt = t(a, title, 28, INK, 400); tt.setPadding(0, dp(a, 6), 0, 0); tl.addView(tt);
        head.addView(tl, new LinearLayout.LayoutParams(0, -2, 1f));
        page.addView(head, new LinearLayout.LayoutParams(-1, -2));
        col.setOrientation(LinearLayout.VERTICAL); page.addView(col, new LinearLayout.LayoutParams(-1, -2));
        sv.addView(page, new FrameLayout.LayoutParams(-1, -2)); root.addView(sv, new FrameLayout.LayoutParams(-1, -1));
        d.setContentView(root);
        Window w = d.getWindow(); if (w != null) { w.setBackgroundDrawable(new ColorDrawable(HealthViews.BG)); w.setLayout(-1, -1); }
        return d;
    }
}
