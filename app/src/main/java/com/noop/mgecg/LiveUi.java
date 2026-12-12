package com.noop.mgecg;

// FILE VERSION 0.133.0 (12 Dec 2026): NEW. The body of the live heart-rate page as he picked it from the mock-ups (12 Dec 12:44, "Build it" after A-D and the mix): under the title and the chips
//   a Live | Calm switch; on Live: the ring with one state line under it, six tiles in band order (a big value, its unit, a small change text and a 5-minute strip; a tap lights the tile's band
//   on the ring), the 5-minute heart-rate graph, the strap tiles (skin, arm angle, steps) and the faster-sync note; on Calm: the breathing ball (6 breaths a minute), HRV / heart rate / breathing
//   and HRV since Calm started. LiveScreen.Controller fills the views; HealthActivity.liveView adds the title, chips and the 'how it is worked out' card around this.

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import static com.noop.mgecg.HealthViews.*;

final class LiveUi {
    private LiveUi() {}

    /** Lane colours, inside out (LiveCalc's). */
    static final int[] LANE_COL = { LiveCalc.C_HR, LiveCalc.C_RHY, LiveCalc.C_BR, LiveCalc.C_HRV, LiveCalc.C_SIG, LiveCalc.C_MOV };

    private static int dpi(Context c, float v) { return Math.round(dp(c, v)); }

    private static TextView tv(Context c, String s, float sp, int color, int weight) {
        TextView t = new TextView(c);
        t.setText(s); t.setTextSize(sp); t.setTextColor(UxKit.muted(c, color)); t.setTypeface(font(c, weight)); t.setIncludeFontPadding(false);
        return t;
    }

    private static LinearLayout.LayoutParams lp(Context c, int w, int h, float topDp) { LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h); p.topMargin = dpi(c, topDp); return p; }

    private static LinearLayout card(Context c, float padDp) {
        LinearLayout l = new LinearLayout(c); l.setOrientation(LinearLayout.VERTICAL); l.setBackground(glass(c, 22));
        l.setPadding(dpi(c, padDp), dpi(c, padDp), dpi(c, padDp), dpi(c, padDp));
        return l;
    }

    private static TextView caps(Context c, String s) { TextView t = tv(c, s, 11, MUT, 600); t.setLetterSpacing(0.12f); return t; }

    private static View dot(Context c, int col) {
        View d = new View(c); GradientDrawable g = new GradientDrawable(); g.setShape(GradientDrawable.OVAL); g.setColor(col); d.setBackground(g);
        d.setLayoutParams(new LinearLayout.LayoutParams(dpi(c, 9), dpi(c, 9)));
        return d;
    }

    /** One tile: dot + name, the value with its unit, the change text on its own line (it ellipsizes before it clips), then (when strip is not null) the strip. Fills value / unit / delta. */
    private static LinearLayout tile(Context c, int lane, String name, float valueSp, TextView[] val, TextView[] unit, TextView[] delta, int idx, LiveCharts.Strip strip, GradientDrawable[] bgOut) {
        LinearLayout t = new LinearLayout(c); t.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable g = new GradientDrawable(); g.setColor(CARD); g.setCornerRadius(dp(c, 20)); g.setStroke(Math.max(1, dpi(c, 1)), 0x0FFFFFFF);
        t.setBackground(g); if (bgOut != null) bgOut[idx] = g;
        t.setPadding(dpi(c, 14), dpi(c, 12), dpi(c, 14), dpi(c, 12));
        LinearLayout top = new LinearLayout(c); top.setOrientation(LinearLayout.HORIZONTAL); top.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams dp0 = new LinearLayout.LayoutParams(dpi(c, 9), dpi(c, 9)); dp0.rightMargin = dpi(c, 8);
        top.addView(dot(c, LANE_COL[lane]), dp0);
        TextView nm = tv(c, name, 11, MUT, 600); nm.setLetterSpacing(0.10f); nm.setSingleLine(true); nm.setEllipsize(android.text.TextUtils.TruncateAt.END);
        top.addView(nm, new LinearLayout.LayoutParams(-2, -2));
        t.addView(top, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout row = new LinearLayout(c); row.setOrientation(LinearLayout.HORIZONTAL); row.setBaselineAligned(true);
        val[idx] = tv(c, "\u2014", valueSp, INK, 400); val[idx].setSingleLine(true);
        row.addView(val[idx], new LinearLayout.LayoutParams(-2, -2));
        unit[idx] = tv(c, "", 14, MUT, 400); unit[idx].setSingleLine(true);
        LinearLayout.LayoutParams up = new LinearLayout.LayoutParams(-2, -2); up.leftMargin = dpi(c, 6); row.addView(unit[idx], up);
        t.addView(row, lp(c, -1, -2, 8));
        delta[idx] = tv(c, "", 10.5f, MUT, 400); delta[idx].setSingleLine(true); delta[idx].setEllipsize(android.text.TextUtils.TruncateAt.END);
        t.addView(delta[idx], lp(c, -1, -2, 4));
        if (strip != null) t.addView(strip, lp(c, -1, dpi(c, 26), 8));
        return t;
    }

    /** Shrinks a tile's value (never below minSp) until it and its unit fit the tile's width: a word such as 'Moving' or '125 ms' at a large font size would clip. Word values start 20 % smaller. */
    static void fit(TextView val, TextView unit, float maxSp, float minSp) {
        try {
            View par = (View) val.getParent(); if (par == null) return;
            int avail = par.getWidth() - par.getPaddingLeft() - par.getPaddingRight(); if (avail <= 0) return;
            CharSequence s = val.getText(); if (s == null || s.length() == 0) return;
            Context c = val.getContext(); float sd = c.getResources().getDisplayMetrics().scaledDensity;
            float cap = Character.isDigit(s.charAt(0)) ? maxSp : maxSp * 0.8f;
            String us = unit == null ? "" : unit.getText().toString();
            float uw = us.length() > 0 ? unit.getPaint().measureText(us) + dp(c, 6) : 0f;
            android.graphics.Paint pt = new android.graphics.Paint(val.getPaint());
            float sp = cap;
            while (sp > minSp) { pt.setTextSize(sp * sd); if (pt.measureText(s.toString()) + uw <= avail - dp(c, 2)) break; sp -= 1f; }
            sp = Math.max(minSp, sp);
            Object last = val.getTag();
            if (!(last instanceof Float) || (Float) last != sp) { val.setTextSize(sp); val.setTag(sp); }
        } catch (Throwable ignored) { }
    }

    /** The selected / unselected look of a Live | Calm segment. */
    static void segStyle(TextView t, boolean on) {
        if (t == null) return;
        GradientDrawable g = new GradientDrawable(); g.setCornerRadius(dp(t.getContext(), 16)); g.setColor(on ? 0xFF1E2A36 : 0x00000000);
        t.setBackground(g); t.setTextColor(on ? INK : MUT);
    }

    /** Adds the switch, the Live box and the Calm box (hidden) to col, and stores every view the controller fills in v. */
    static void addBody(final Context c, LinearLayout col, final LiveScreen.Views v) {
        // the switch
        LinearLayout seg = new LinearLayout(c); seg.setOrientation(LinearLayout.HORIZONTAL); seg.setPadding(dpi(c, 3), dpi(c, 3), dpi(c, 3), dpi(c, 3));
        GradientDrawable sg = new GradientDrawable(); sg.setColor(0xFF11161C); sg.setCornerRadius(dp(c, 19)); sg.setStroke(Math.max(1, dpi(c, 1)), 0x14FFFFFF); seg.setBackground(sg);
        v.segLive = tv(c, "Live", 14, INK, 400); v.segCalm = tv(c, "Calm", 14, MUT, 400);
        for (TextView t : new TextView[] { v.segLive, v.segCalm }) { t.setGravity(Gravity.CENTER); t.setPadding(0, dpi(c, UxKit.bigTaps(c) ? 12 : 8), 0, dpi(c, UxKit.bigTaps(c) ? 12 : 8)); seg.addView(t, new LinearLayout.LayoutParams(0, -2, 1f)); }
        segStyle(v.segLive, true); segStyle(v.segCalm, false);
        v.segLive.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View x) { v.showMode(LiveScreen.MODE_LIVE); } });
        v.segCalm.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View x) { v.showMode(LiveScreen.MODE_CALM); } });
        col.addView(seg, lp(c, -1, -2, 0));

        // ---------------------------------------------------------------- Live
        v.liveBox = new LinearLayout(c); v.liveBox.setOrientation(LinearLayout.VERTICAL);
        LinearLayout ringCard = card(c, 12);
        int ow = Math.min(c.getResources().getDisplayMetrics().widthPixels - dpi(c, 60), dpi(c, 352));      // as a ring page's big ring (333 dp on a 393 dp phone)
        v.ring = new LiveHrRing(c);
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(ow, ow); rp.gravity = Gravity.CENTER_HORIZONTAL;
        ringCard.addView(v.ring, rp);
        v.state = tv(c, "", 13.5f, INK, 400); v.state.setGravity(Gravity.CENTER); v.state.setVisibility(View.GONE);
        ringCard.addView(v.state, lp(c, -1, -2, 8));
        v.liveBox.addView(ringCard, lp(c, -1, -2, 12));
        int[] kinds = { LiveCharts.Strip.RANGE, LiveCharts.Strip.TICKS, LiveCharts.Strip.LINE, LiveCharts.Strip.LINE, LiveCharts.Strip.LINE, LiveCharts.Strip.SPANS };
        for (int r0 = 0; r0 < 3; r0++) {
            LinearLayout row = new LinearLayout(c); row.setOrientation(LinearLayout.HORIZONTAL);
            for (int c0 = 0; c0 < 2; c0++) {
                final int k = r0 * 2 + c0;
                v.strip[k] = new LiveCharts.Strip(c, kinds[k], LANE_COL[k]);
                LinearLayout t = tile(c, k, LiveHist.NAMES[k], 38, v.tileVal, v.tileUnit, v.tileDelta, k, v.strip[k], v.tileBg);
                v.tile[k] = t; t.setClickable(true);
                t.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View x) { v.light(k); } });
                LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, -2, 1f); if (c0 == 1) tp.leftMargin = dpi(c, 8);
                row.addView(t, tp);
            }
            v.liveBox.addView(row, lp(c, -1, -2, 8));
        }
        v.liveBox.addView(tv(c, "Strips: the last 5 minutes. Tap a tile to light its band on the ring.", 11, MUT, 400), lp(c, -1, -2, 8));
        LinearLayout gc = card(c, 16);
        gc.addView(caps(c, "HEART RATE, LAST 5 MINUTES"));
        v.hrGraph = new LiveCharts.Graph(c, LiveCalc.C_HR);
        gc.addView(v.hrGraph, lp(c, -1, dpi(c, 190), 8));
        gc.addView(tv(c, "Line = 5 s average. Gold ticks = early beats; orange = the arm moving.", 10.5f, MUT, 400), lp(c, -1, -2, 6));
        v.liveBox.addView(gc, lp(c, -1, -2, 12));
        LinearLayout sc = card(c, 14);
        LinearLayout sr = new LinearLayout(c); sr.setOrientation(LinearLayout.HORIZONTAL);
        String[] sn = { "SKIN", "ARM ANGLE", "STRAP STEPS" };
        for (int k = 0; k < 3; k++) {
            LinearLayout cell = new LinearLayout(c); cell.setOrientation(LinearLayout.VERTICAL);
            TextView l = tv(c, sn[k], 10.5f, MUT, 600); l.setLetterSpacing(0.10f); l.setSingleLine(true); cell.addView(l, new LinearLayout.LayoutParams(-2, -2));
            v.strapVal[k] = tv(c, "—", 22, INK, 400); v.strapVal[k].setSingleLine(true); cell.addView(v.strapVal[k], lp(c, -2, -2, 6));
            sr.addView(cell, new LinearLayout.LayoutParams(0, -2, 1f));
        }
        sc.addView(sr, new LinearLayout.LayoutParams(-1, -2));
        v.strapAge = tv(c, "Strap records: waiting", 10.5f, MUT, 400); sc.addView(v.strapAge, lp(c, -2, -2, 8));
        v.liveBox.addView(sc, lp(c, -1, -2, 12));
        v.liveBox.addView(tv(c, "Faster sync is on while this screen is open: the strap's per-second records arrive a few seconds old.", 11, GOLD, 400), lp(c, -1, -2, 10));
        col.addView(v.liveBox, lp(c, -1, -2, 0));

        // ---------------------------------------------------------------- Calm
        v.calmBox = new LinearLayout(c); v.calmBox.setOrientation(LinearLayout.VERTICAL); v.calmBox.setVisibility(View.GONE);
        LinearLayout pc = card(c, 12);
        v.pacer = new LiveCharts.Pacer(c);
        pc.addView(v.pacer, new LinearLayout.LayoutParams(-1, dpi(c, 250)));
        v.calmRate = tv(c, "Guide 6 /min  ·  you — /min", 13, MUT, 400); v.calmRate.setGravity(Gravity.CENTER);
        pc.addView(v.calmRate, lp(c, -1, -2, 8));
        v.calmBox.addView(pc, lp(c, -1, -2, 12));
        LinearLayout cr = new LinearLayout(c); cr.setOrientation(LinearLayout.HORIZONTAL);
        int[] cl = { 3, 0, 2 };
        String[] cn = { "HRV", "HEART", "BREATH" };      // short names: three tiles leave 75 dp of text width on a 360 dp phone
        for (int k = 0; k < 3; k++) {
            LinearLayout t = tile(c, cl[k], cn[k], 30, v.calmVal, v.calmUnit, v.calmDelta, k, null, null);
            LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, -2, 1f); if (k > 0) tp.leftMargin = dpi(c, 8);
            cr.addView(t, tp);
        }
        v.calmBox.addView(cr, lp(c, -1, -2, 8));
        LinearLayout hc = card(c, 16);
        hc.addView(caps(c, "HRV SINCE YOU STARTED"));
        v.hrvGraph = new LiveCharts.Graph(c, LiveCalc.C_HRV);
        hc.addView(v.hrvGraph, lp(c, -1, dpi(c, 170), 8));
        hc.addView(tv(c, "Pulse-sensor HRV reads higher than an ECG (often 1.5 to 2 times): compare it only with itself.", 10.5f, MUT, 400), lp(c, -1, -2, 6));
        v.calmBox.addView(hc, lp(c, -1, -2, 12));
        col.addView(v.calmBox, lp(c, -1, -2, 0));
    }
}
