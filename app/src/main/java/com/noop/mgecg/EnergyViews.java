package com.noop.mgecg;

// FILE VERSION 0.127.0 (9 Dec 2026, review fixes E2): the detail page and the weight / height form are kept in a list and closed by dismissAll (ActivityActivity.onDestroy); the form's
//   Save stays open on a typing error and keeps what was typed; the hours card draws one bar per real hour (23 / 24 / 25 on the clock-change days) with the clock under it; a profile
//   whose heart rate cannot be used says so on the card.
// FILE VERSION 0.127.0 (9 Dec 2026): NEW (agent E). The Activity page's ENERGY card (under the Active ring) and its detail page (a full-screen dialog, as Healthspan): the burn-rate ring
//   (EnergyRing, drawn by LaneRingView), four chips, and on the detail page the split by part (moving / still / asleep / no record / food), the hours, the last 7 days, the daily need (maintenance,
//   not advice), where the pulse lock was lost, how it is worked out, and the weight / height / work-hours form. Display only: the numbers come from EnergyStore.load on a worker thread;
//   saving the form writes preferences only and asks the page to load again. Every number is labelled an estimate.

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.RectF;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.lang.ref.WeakReference;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

import static com.noop.mgecg.HealthViews.*;

final class EnergyViews {
    private EnergyViews() {}

    static final int AMBER = EnergyRing.AMBER;

    // ------------------------------------------------------------------ E2: open dialogs (UI thread only), closed when their page is destroyed
    private static final List<WeakReference<Dialog>> OPEN = new ArrayList<>();
    private static void track(Activity a, Dialog d) {
        d.setOwnerActivity(a);
        for (Iterator<WeakReference<Dialog>> it = OPEN.iterator(); it.hasNext(); ) if (it.next().get() == null) it.remove();
        OPEN.add(new WeakReference<>(d));
    }
    /** Closes every energy dialog owned by a (call from onDestroy). */
    static void dismissAll(Activity a) {
        for (Iterator<WeakReference<Dialog>> it = OPEN.iterator(); it.hasNext(); ) {
            Dialog d = it.next().get();
            if (d == null) { it.remove(); continue; }
            if (d.getOwnerActivity() != a) continue;
            try { if (d.isShowing()) d.dismiss(); } catch (Throwable ignored) { }
            it.remove();
        }
    }

    private static int dpi(Context c, float v) { return Math.round(dp(c, v)); }
    private static TextView text(Context c, String s, float sp, int col, int w) { TextView t = HeartGraph.label(c, s, sp, col, w); t.setLineSpacing(0, 1.2f); return t; }
    private static TextView caps(Context c, String s) { TextView t = HeartGraph.label(c, s, 11, MUT, 400); t.setLetterSpacing(0.16f); return t; }
    private static LinearLayout card(Context c, String title) {
        LinearLayout l = new LinearLayout(c); l.setOrientation(LinearLayout.VERTICAL); l.setBackground(glass(c, 22));
        int p = dpi(c, 16); l.setPadding(p, p, p, dpi(c, 18));
        if (title != null) l.addView(caps(c, title));
        return l;
    }

    // ------------------------------------------------------------------ the card on the Activity page
    /** o null = still loading. reload: run after the inputs are saved (the page loads the estimate again). */
    static View card(final Activity a, final EnergyStore.Out o, final Runnable reload) {
        LinearLayout l = card(a, "ENERGY  ·  ESTIMATE");
        if (o == null) { l.addView(text(a, "Working out the energy estimate…", 13, MUT, 400), HeartGraph.lp(a, -1, -2, 8)); return l; }
        if (o.needInput) {
            l.addView(text(a, "Type your weight and height once to see how much energy you use, minute by minute, from the strap's own records. They stay on this phone.", 13, INK, 400), HeartGraph.lp(a, -1, -2, 8));
            TextView b = HeartGraph.pill(a, "Type weight and height", AMBER, 0xFF1A0F00);
            b.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { askInputs(a, o, reload); } });
            l.addView(b, HeartGraph.lp(a, -2, -2, 12));
            return l;
        }
        if (o.noData || o.r == null || o.ring == null) { l.addView(text(a, o.why.isEmpty() ? "No estimate for this day." : o.why, 13, MUT, 400), HeartGraph.lp(a, -1, -2, 8)); return l; }
        int w = Math.min(a.getResources().getDisplayMetrics().widthPixels - dpi(a, 72), dpi(a, 320));
        LaneRingView rv = new LaneRingView(a, o.ring, true);
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(w, w); rp.topMargin = dpi(a, 8); rp.gravity = Gravity.CENTER_HORIZONTAL;
        l.addView(rv, rp);
        l.addView(chips(a, o.chips), HeartGraph.lp(a, -1, -2, 10));
        EnergyModel.Day d = o.r.view;
        StringBuilder s = new StringBuilder();
        if (d.band != null && !Double.isNaN(d.band.p2)) s.append(EnergyRing.kcal(d.total)).append(" kcal ").append(EnergyRing.whole(d, o.nowTs) ? "that day" : "so far").append(", range ").append(EnergyRing.kcal(d.band.p2)).append("–").append(EnergyRing.kcal(d.band.p97)).append(". ");
        if (!Double.isNaN(o.r.need)) s.append("Daily need about ").append(EnergyRing.kcal(o.r.need)).append(" kcal (keeps weight steady). ");
        if (o.r.p.rateMed) s.append(EnergyRing.MED).append(" ");
        if (!o.r.p.hrOk) s.append(EnergyRing.HR_OFF).append(" ");
        s.append("Tap for the detail.");
        l.addView(text(a, s.toString(), 12, MUT, 400), HeartGraph.lp(a, -1, -2, 10));
        l.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { showDetail(a, o, reload); } });
        l.setContentDescription(o.ring.desc);
        return l;
    }

    /** Two chips to a row, as the ring pages' lane chips: a coloured dot, the name, the value, a second line. */
    static View chips(Context c, String[][] ch) {
        LinearLayout grid = new LinearLayout(c); grid.setOrientation(LinearLayout.VERTICAL);
        LinearLayout row = null;
        for (int k = 0; k < ch.length; k++) {
            if (k % 2 == 0) { row = new LinearLayout(c); row.setOrientation(LinearLayout.HORIZONTAL); grid.addView(row, HeartGraph.lp(c, -1, -2, k == 0 ? 0 : 6)); }
            int col; try { col = Integer.parseInt(ch[k][3]); } catch (Exception e) { col = INK; }
            LinearLayout cell = new LinearLayout(c); cell.setOrientation(LinearLayout.VERTICAL); cell.setPadding(dpi(c, 10), dpi(c, 7), dpi(c, 10), dpi(c, 7));
            android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable(); bg.setColor(0x0DFFFFFF); bg.setCornerRadius(dp(c, 12)); bg.setStroke(Math.max(1, dpi(c, 1)), alpha(col, 0.45f)); cell.setBackground(bg);
            TextView nm = HeartGraph.label(c, "● " + ch[k][0], 12.5f, INK, 400);
            android.text.SpannableString ss = new android.text.SpannableString(nm.getText()); ss.setSpan(new android.text.style.ForegroundColorSpan(col), 0, 1, 0); nm.setText(ss);
            cell.addView(nm);
            cell.addView(HeartGraph.label(c, ch[k][1], 17, INK, 600), HeartGraph.lp(c, -2, -2, 2));
            cell.addView(HeartGraph.label(c, ch[k][2], 11, MUT, 400), HeartGraph.lp(c, -2, -2, 1));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1f); if (k % 2 == 1) p.leftMargin = dpi(c, 6);
            row.addView(cell, p);
        }
        if (row != null && ch.length % 2 == 1) row.addView(new View(c), new LinearLayout.LayoutParams(0, 1, 1f));
        return grid;
    }

    // ------------------------------------------------------------------ the inputs
    private static EditText field(Context c, String hint, String val, boolean decimal) {
        EditText e = new EditText(c); e.setHint(hint); e.setText(val); e.setTextColor(INK); e.setHintTextColor(MUT); e.setTextSize(16);
        e.setInputType(decimal ? InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL : InputType.TYPE_CLASS_TEXT);
        e.setBackground(glass(c, 12)); int pd = dpi(c, 10); e.setPadding(pd, pd, pd, pd); return e;
    }

    static void askInputs(final Activity a, final EnergyStore.Out o, final Runnable reload) {
        final LinearLayout box = new LinearLayout(a); box.setOrientation(LinearLayout.VERTICAL); box.setPadding(dpi(a, 20), dpi(a, 8), dpi(a, 20), 0);
        final EditText[] f = form(a, box, o);
        final AlertDialog dlg = new AlertDialog.Builder(a).setTitle("Weight and height").setView(box)
                .setPositiveButton("Save", null)                                         // E2: set after show(), so a typing error does not close the form
                .setNegativeButton("Cancel", null).create();
        track(a, dlg);
        dlg.show();
        dlg.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { if (saveForm(a, f, reload)) dlg.dismiss(); } });
    }

    /** The three fields with their words, added to box; returns {weight, height, work}. */
    private static EditText[] form(Context c, LinearLayout box, EnergyStore.Out o) {
        double w = o != null ? o.weight : Double.NaN, h = o != null ? o.height : Double.NaN;
        EditText fw = field(c, "Weight in kg", Double.isNaN(w) ? "" : EnergyStore.fmt1(w), true), fh = field(c, "Height in cm", Double.isNaN(h) ? "" : EnergyStore.fmt1(h), true);
        EditText fk = field(c, "Work hours, e.g. 07:30-15:30 (blank = none)", o == null ? "" : o.work, false);
        box.addView(HeartGraph.label(c, "Weight (kg); the same weight the Rockport walk test uses", 12, MUT, 400), HeartGraph.lp(c, -1, -2, 8)); box.addView(fw, HeartGraph.lp(c, -1, -2, 4));
        box.addView(HeartGraph.label(c, "Height (cm)", 12, MUT, 400), HeartGraph.lp(c, -1, -2, 10)); box.addView(fh, HeartGraph.lp(c, -1, -2, 4));
        box.addView(HeartGraph.label(c, "Work hours (optional, for one chip)", 12, MUT, 400), HeartGraph.lp(c, -1, -2, 10)); box.addView(fk, HeartGraph.lp(c, -1, -2, 4));
        return new EditText[] { fw, fh, fk };
    }

    private static boolean saveForm(Activity a, EditText[] f, Runnable reload) {
        String err = EnergyStore.save(a.getApplicationContext(), f[0].getText().toString(), f[1].getText().toString(), f[2].getText().toString());
        if (!err.isEmpty()) { Toast.makeText(a, err, Toast.LENGTH_LONG).show(); return false; }
        Toast.makeText(a, "Saved. Working out the estimate…", Toast.LENGTH_SHORT).show();
        if (reload != null) reload.run();
        return true;
    }

    // ------------------------------------------------------------------ the detail page
    static void showDetail(final Activity a, final EnergyStore.Out o, final Runnable reload) {
        if (o == null || o.r == null || o.ring == null) return;
        final Dialog dlg = new Dialog(a, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);
        track(a, dlg);
        LinearLayout root = new LinearLayout(a); root.setOrientation(LinearLayout.VERTICAL); root.setBackgroundColor(BG);
        int pad = dpi(a, 16); root.setPadding(pad, dpi(a, 30), pad, dpi(a, 14));
        LinearLayout top = new LinearLayout(a); top.setOrientation(LinearLayout.HORIZONTAL); top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(HeartGraph.label(a, "Energy", 22, INK, 300));
        // was: top.addView(HeartGraph.label(a, "  estimate · " + new SimpleDateFormat("EEE d MMM", Locale.UK).format(new Date((o.dayStart + 6 * 3600L) * 1000L)), 12, MUT, 400));      // 0.155.0 SCREENS (was)
        top.addView(HeartGraph.label(a, "  estimate · " + new SimpleDateFormat("EEE d MMM", Locale.UK).format(new Date((o.dayStart + 6 * 3600L) * 1000L)), 12, MUT, 400), new LinearLayout.LayoutParams(0, -2, 1f));      // 0.155.0 SCREENS
        // was: top.addView(new View(a), new LinearLayout.LayoutParams(0, 1, 1f));      // 0.155.0 SCREENS (was)
        TextView close = HeartGraph.pill(a, "Close", 0x1AFFFFFF, INK);
        close.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { dlg.dismiss(); } });
        top.addView(close);
        root.addView(top);
        LinearLayout col = new LinearLayout(a); col.setOrientation(LinearLayout.VERTICAL);
        ScrollView sv = new ScrollView(a); sv.addView(col); root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
        TimeZone tz = TimeZone.getDefault(); EnergyModel.Result R = o.r; EnergyModel.Day d = R.view;

        // the ring and its chips
        LinearLayout rc = card(a, null);
        int w = Math.min(a.getResources().getDisplayMetrics().widthPixels - dpi(a, 64), dpi(a, 360));
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(w, w); rp.gravity = Gravity.CENTER_HORIZONTAL;
        rc.addView(new LaneRingView(a, o.ring, true), rp);
        rc.addView(chips(a, o.chips), HeartGraph.lp(a, -1, -2, 10));
        rc.addView(text(a, o.ring.legend, 11.5f, MUT, 400), HeartGraph.lp(a, -1, -2, 10));
        col.addView(rc, HeartGraph.lp(a, -1, -2, 14));

        // by part
        final boolean whole = EnergyRing.whole(d, o.nowTs);
        LinearLayout pc = card(a, whole ? "THAT DAY BY PART" : "TODAY SO FAR BY PART");
        pc.addView(HeartGraph.label(a, EnergyRing.kcal(d.total) + " kcal" + (d.band != null && !Double.isNaN(d.band.p2) ? "   range " + EnergyRing.kcal(d.band.p2) + "–" + EnergyRing.kcal(d.band.p97) : ""), 22, INK, 300), HeartGraph.lp(a, -2, -2, 6));
        String[][] parts = EnergyRing.parts(d);
        int[] pv = new int[parts.length], pcol = new int[parts.length];
        double[] pk = { d.partKcal[EnergyModel.P_MOVE], d.partKcal[EnergyModel.P_STILL], d.partKcal[EnergyModel.P_SLEEP], d.partKcal[EnergyModel.P_NONE], d.food };
        for (int k = 0; k < parts.length; k++) { pv[k] = (int) Math.max(0, Math.round(pk[k])); pcol[k] = Integer.parseInt(parts[k][3]); }
        pc.addView(new ActivityActivity.StackBar(a, pv, pcol), HeartGraph.lp(a, -1, dpi(a, 14), 10));
        for (String[] p : parts) {
            LinearLayout r = new LinearLayout(a); r.setOrientation(LinearLayout.HORIZONTAL);
            TextView nm = HeartGraph.label(a, "● " + p[0], 13, INK, 400);
            android.text.SpannableString ss = new android.text.SpannableString(nm.getText()); ss.setSpan(new android.text.style.ForegroundColorSpan(Integer.parseInt(p[3])), 0, 1, 0); nm.setText(ss);
            r.addView(nm, new LinearLayout.LayoutParams(0, -2, 1f));
            r.addView(HeartGraph.label(a, p[2] + "   ", 12, MUT, 400));
            r.addView(HeartGraph.label(a, p[1] + " kcal", 13, INK, 600));
            pc.addView(r, HeartGraph.lp(a, -1, -2, 8));
        }
        pc.addView(text(a, "Moving, still and asleep are the Active ring's own minutes (the Activity screen's detector and the strap's sleep state). No record = minutes the strap sent nothing, "
                + "filled at 1.2 times your resting rate (0.95 inside the night). Food = the energy of digesting it, about 10 % of the day.", 11.5f, MUT, 400), HeartGraph.lp(a, -1, -2, 10));
        col.addView(pc, HeartGraph.lp(a, -1, -2, 12));

        // by the hour
        LinearLayout hc = card(a, "BY THE HOUR  ·  KCAL");
        int nh = d.hourKcal.length; int[] hv = new int[nh]; String[] hl = new String[nh]; int hmax = 0;
        for (int h = 0; h < nh; h++) { hv[h] = (int) Math.round(d.hourKcal[h]); hmax = Math.max(hmax, hv[h]); hl[h] = EnergyRing.clock(o.dayStart, h * 60, tz).substring(0, 2); }
        hc.addView(new HourBars(a, hv, hl, AMBER), HeartGraph.lp(a, -1, dpi(a, 96), 10));
        hc.addView(text(a, R.peakHour < 0 ? "No hour yet." : "Each bar is one clock hour from 04:00" + (nh == 24 ? "" : " (" + nh + " hours: the clocks changed that night)") + ", without food. Busiest hour " + EnergyRing.clock(o.dayStart, R.peakHour * 60, tz) + "–"
                + EnergyRing.clock(o.dayStart, R.peakHour * 60 + 60, tz) + ": " + EnergyRing.kcal(R.peakHourKcal) + " kcal; the tallest bar is " + hmax + " kcal.", 11.5f, MUT, 400), HeartGraph.lp(a, -1, -2, 8));
        col.addView(hc, HeartGraph.lp(a, -1, -2, 12));

        // last 7 days
        LinearLayout wc = card(a, "LAST 7 DAYS  ·  KCAL A DAY");
        wc.addView(new WeekBars(a, R.week, R.need, o.dayStart, whole), HeartGraph.lp(a, -1, dpi(a, 150), 10));
        wc.addView(text(a, "Each bar is a day's total with food; the thin line is its range. Days with under 18 hours of records are dim (more of them is filled in). "
                + (Double.isNaN(R.need) ? "" : "Dashed: your daily need. ") + (whole ? "" : "Today is so far."), 11.5f, MUT, 400), HeartGraph.lp(a, -1, -2, 8));
        col.addView(wc, HeartGraph.lp(a, -1, -2, 12));

        // the need
        LinearLayout nc = card(a, "YOUR DAILY NEED");
        nc.addView(text(a, EnergyRing.needText(R), 13, INK, 400), HeartGraph.lp(a, -1, -2, 8));
        col.addView(nc, HeartGraph.lp(a, -1, -2, 12));

        // the pulse lock
        LinearLayout lc = card(a, "WHERE THE PULSE LOCK WAS LOST");
        lc.addView(text(a, EnergyRing.lockText(d, tz), 13, INK, 400), HeartGraph.lp(a, -1, -2, 8));
        String[] st = EnergyRing.lockStretches(d, tz, 12);
        for (String s : st) lc.addView(HeartGraph.label(a, s, 12, MUT, 400), HeartGraph.lp(a, -1, -2, 5));
        if (d.lost.size() > st.length) lc.addView(HeartGraph.label(a, "and " + (d.lost.size() - st.length) + " shorter or earlier stretches", 12, MUT, 400), HeartGraph.lp(a, -1, -2, 5));
        col.addView(lc, HeartGraph.lp(a, -1, -2, 12));

        // the inputs
        LinearLayout fc = card(a, "YOUR DETAILS");
        final EditText[] f = form(a, fc, o);
        fc.addView(HeartGraph.label(a, "Age " + (int) Math.floor(R.p.age) + ", " + (R.p.male ? "male" : "female") + ", maximum heart rate " + Math.round(R.p.hrMax)
                + ": from your Healthspan details.", 12, MUT, 400), HeartGraph.lp(a, -1, -2, 10));
        TextView save = HeartGraph.pill(a, "Save", AMBER, 0xFF1A0F00);
        save.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { if (saveForm(a, f, reload)) dlg.dismiss(); } });
        fc.addView(save, HeartGraph.lp(a, -2, -2, 12));
        col.addView(fc, HeartGraph.lp(a, -1, -2, 12));

        // how
        final TextView how = text(a, EnergyRing.how(R), 12, MUT, 400); how.setVisibility(View.GONE);
        final TextView hb = HeartGraph.pill(a, "How it is worked out", 0x1AFFFFFF, INK);
        hb.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { how.setVisibility(how.getVisibility() == View.GONE ? View.VISIBLE : View.GONE); } });
        col.addView(hb, HeartGraph.lp(a, -2, -2, 14)); col.addView(how, HeartGraph.lp(a, -1, -2, 8));
        TextView foot = HeartGraph.label(a, EnergyRing.ESTIMATE + " Research only; not a medical device.", 11, MUT, 400); foot.setGravity(Gravity.CENTER);
        col.addView(foot, HeartGraph.lp(a, -1, -2, 18));
        dlg.setContentView(root);
        dlg.show();
    }

    // ------------------------------------------------------------------ E2: the hours (as ActivityPlus.HourBars, but one bar per real hour, with the clock hour under every 4th)
    static final class HourBars extends View {
        private final int[] v; private final String[] lab; private final int max, color;
        HourBars(Context c, int[] v, String[] lab, int color) { super(c); this.v = v; this.lab = lab; this.color = color; int m = 0; for (int x : v) m = Math.max(m, x); this.max = Math.max(1, m); }
        @Override protected void onDraw(Canvas cv) {
            try {
                Context c = getContext(); int n = Math.max(1, v.length);
                float w = getWidth(), h = getHeight(), labelH = dp(c, 14), plotH = h - labelH, gap = dp(c, 2);
                float bw = (w - gap * (n - 1)) / n;
                Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
                Paint lp = paint(MUT); lp.setTextSize(dp(c, 9.5f)); lp.setTextAlign(Paint.Align.CENTER); lp.setTypeface(font(c, 400));
                for (int i = 0; i < v.length; i++) {
                    float x = i * (bw + gap);
                    p.setColor(0x14FFFFFF); cv.drawRoundRect(new RectF(x, 0, x + bw, plotH), dp(c, 2), dp(c, 2), p);
                    float f = Math.min(1f, v[i] / (float) max);
                    if (f > 0f) { p.setColor(color); float top = plotH - Math.max(dp(c, 2), plotH * f); cv.drawRoundRect(new RectF(x, top, x + bw, plotH), dp(c, 2), dp(c, 2), p); }
                    if (i % 4 == 0 && lab != null && i < lab.length) cv.drawText(lab[i], x + bw / 2f, h - dp(c, 2), lp);
                }
            } catch (Throwable ignored) { }
        }
    }

    // ------------------------------------------------------------------ the last 7 days
    static final class WeekBars extends View {
        private final List<EnergyModel.Day> days; private final double need; private final long viewDay; private final boolean viewWhole;
        WeekBars(Context c, List<EnergyModel.Day> days, double need, long viewDay, boolean viewWhole) { super(c); this.days = days; this.need = need; this.viewDay = viewDay; this.viewWhole = viewWhole; }
        @Override protected void onDraw(Canvas cv) {
            try {
                Context c = getContext(); float dn = dp(c, 1);
                float w = getWidth(), h = getHeight(), top = 18f * dn, bot = h - 22f * dn; int n = 7;
                double max = Double.isNaN(need) ? 0 : need;
                for (EnergyModel.Day d : days) if (d != null) { max = Math.max(max, d.total); if (d.band != null && !Double.isNaN(d.band.p97)) max = Math.max(max, d.band.p97); }
                if (max <= 0) return; max = Math.ceil(max / 500.0) * 500.0;
                float slot = w / n, bw = slot * 0.46f;
                Paint p = new Paint(Paint.ANTI_ALIAS_FLAG), lab = paint(MUT); lab.setTypeface(font(c, 400)); lab.setTextSize(10f * dn); lab.setTextAlign(Paint.Align.CENTER);
                Paint val = paint(INK); val.setTypeface(font(c, 400)); val.setTextSize(10f * dn); val.setTextAlign(Paint.Align.CENTER);
                SimpleDateFormat f = new SimpleDateFormat("EEE", Locale.UK);
                int off = n - days.size();
                for (int i = 0; i < n; i++) {
                    float cx = slot * i + slot / 2f;
                    p.setColor(0x0DFFFFFF); cv.drawRoundRect(new RectF(cx - bw / 2, top, cx + bw / 2, bot), 5f * dn, 5f * dn, p);
                    long ds = ActivityStore.shiftDay(viewDay, i - (n - 1));
                    EnergyModel.Day d = i >= off ? days.get(i - off) : null;
                    boolean last = i == n - 1;
                    if (d != null && !Double.isNaN(d.total)) {
                        float y = bot - (float) ((bot - top) * d.total / max);
                        boolean full = d.complete();
                        p.setColor(alpha(AMBER, full || (last && !viewWhole) ? 0.92f : 0.40f));
                        cv.drawRoundRect(new RectF(cx - bw / 2, y, cx + bw / 2, bot), 5f * dn, 5f * dn, p);
                        if (d.band != null && !Double.isNaN(d.band.p2)) {
                            float y0 = bot - (float) ((bot - top) * d.band.p2 / max), y1 = bot - (float) ((bot - top) * d.band.p97 / max);
                            p.setColor(0xB3FFFFFF); p.setStrokeWidth(1.2f * dn); cv.drawLine(cx, y0, cx, y1, p); cv.drawLine(cx - 4 * dn, y1, cx + 4 * dn, y1, p); cv.drawLine(cx - 4 * dn, y0, cx + 4 * dn, y0, p);
                            y = Math.min(y, y1);
                        }
                        val.setColor(last ? INK : MUT);
                        cv.drawText(String.format(Locale.UK, "%.1fk", d.total / 1000.0), cx, y - 4f * dn, val);
                    }
                    lab.setColor(last ? INK : MUT);
                    cv.drawText(f.format(new Date((ds + 6 * 3600L) * 1000L)), cx, h - 6f * dn, lab);
                }
                if (!Double.isNaN(need)) {
                    Paint dash = new Paint(Paint.ANTI_ALIAS_FLAG); dash.setStyle(Paint.Style.STROKE); dash.setColor(INK); dash.setStrokeWidth(1f * dn);
                    dash.setPathEffect(new DashPathEffect(new float[] { 5f * dn, 4f * dn }, 0));
                    float gy = bot - (float) ((bot - top) * need / max); cv.drawLine(0, gy, w, gy, dash);
                }
            } catch (Throwable ignored) { }
        }
    }
}
